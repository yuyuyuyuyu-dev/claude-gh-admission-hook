package dev.yuyuyuyuyu.claudeghadmissionhook

private val PUSH_EVERY_TAG_FLAGS = listOf("--tags")
private val PUSH_VALUE_FLAGS =
    listOf(
        "-o",
        "--push-option",
        "--repo",
        "--receive-pack",
        "--exec",
        "--recurse-submodules",
    )
private const val PUSH_SETTINGS =
    """^(push\.(followtags|default)|remote\.pushdefault|remote\..*\.(mirror|push)|branch\..*\.(merge|remote|pushremote))$"""
const val BRANCH_REF = "refs/heads/"
const val TAG_REF = "refs/tags/"
const val EVERY_TAG = "${TAG_REF}*"
const val PUSH_COMMAND = "`git push -u origin refs/heads/NON-DEFAULT-BRANCH`"
const val TAG_PUSH_COMMAND = "`git push origin refs/tags/TAG`"

class Push(
    val globals: List<String>,
    val remote: String?,
    val refspecs: List<String>,
    val forced: Boolean,
    val forcesEveryRef: Boolean,
    val whyTagsAreSent: String?,
) {
    val bare get() = refspecs.isEmpty()

    val sendsBranches get() = bare || refspecs.any(::reachesABranch)
}

fun checkPush(
    globals: List<Token>,
    rest: List<Token>,
): Verdict {
    val push = readPush(globals, rest)
    val verdict =
        checkPushedBranches(rest)
            ?: checkPushedWords(rest)
            ?: push.whyTagsAreSent?.let { checkTagPush(rest = rest, push = push) }
            ?: push.refspecs.find { !reachesABranch(it) && !sendsATag(it) }?.let { refspec ->
                Verdict.Deny(
                    "`git push` names $refspec, and a bare name reaches a tag when a tag has that name, so it " +
                        "cannot be shown that no tag is sent to the remote. Name the branch in full, as in " +
                        "$PUSH_COMMAND.",
                )
            } ?: globals.find { !literal(it) }?.let { token ->
            Verdict.Deny(
                "${shown(token)} comes ahead of `git push` and out of a shell expansion, so the git configuration " +
                    "the push would run under cannot be looked up. Write it out literally.",
            )
        } ?: Verdict.PassIfPushLeavesTags(push)
    return writesOf(push = push, verdict = verdict)
}

private fun readPush(
    globals: List<Token>,
    rest: List<Token>,
): Push {
    val forcesEveryRef = forces(rest)
    val everyTag = matched(flagNames(rest), PUSH_EVERY_TAG_FLAGS) != null
    val refspecs = refspecs(rest) + listOfNotNull(EVERY_TAG.takeIf { everyTag })
    return Push(
        globals.map { it.value },
        remote = words(rest).firstOrNull(),
        refspecs = refspecs,
        forced = forcesEveryRef || refspecs.any { it.startsWith('+') },
        forcesEveryRef = forcesEveryRef,
        whyTagsAreSent = whyTagsAreSent(rest = rest, refspecs = refspecs, everyTag = everyTag),
    )
}

private fun writesOf(
    push: Push,
    verdict: Verdict,
): Verdict {
    val branchWrite = if (push.forced) Write.FORCE_PUSH_NON_DEFAULT_BRANCH else Write.PUSH_NON_DEFAULT_BRANCH
    val branchVerdict =
        if (push.sendsBranches || push.whyTagsAreSent == null) Verdict.Writes(branchWrite, verdict) else verdict
    return push.whyTagsAreSent?.let { Verdict.Writes(Write.PUSH_TAG, branchVerdict, because = it) } ?: branchVerdict
}

private fun checkPushedWords(rest: List<Token>) =
    rest.find { splits(it) }?.let { splitting("push", it, "no tag is sent to the remote") }
        ?: rest.find { !literal(it) }?.let { token ->
            Verdict.Deny(
                "An argument of `git push` (${shown(token)}) comes out of a shell expansion, so it could turn out to " +
                    "be --tags or a refs/tags/ refspec, and it cannot be shown that no tag is sent to the remote. " +
                    "Write the remote and the branch out literally, as in $PUSH_COMMAND.",
            )
        }

private fun refspecs(args: List<Token>) = words(args).drop(1)

private fun words(args: List<Token>): List<String> {
    val words = mutableListOf<String>()
    var flagsEnded = false
    val rest = args.iterator()

    while (rest.hasNext()) {
        val value = rest.next().value
        when {
            flagsEnded || !value.startsWith('-') -> words += value
            value == "--" -> flagsEnded = true
            value in PUSH_VALUE_FLAGS && rest.hasNext() -> rest.next()
        }
    }

    return words
}

fun reachesABranch(given: String): Boolean {
    val refspec = given.removePrefix("+")
    return if (':' in refspec) {
        refspec.substringAfter(':').startsWith(BRANCH_REF)
    } else {
        refspec == "HEAD" || refspec.startsWith(BRANCH_REF)
    }
}

fun judge(
    push: Push,
    directory: String?,
    enabled: (Write) -> Boolean,
    access: Access,
): List<Verdict> {
    val found =
        try {
            settings(push.globals, PUSH_SETTINGS, directory)
        } catch (unanswered: Unanswered) {
            return listOf(
                Verdict.Deny(
                    "`git push` is let through only after this hook has looked at the git configuration it would " +
                        "run under, and that could not be done: `git config` ${unanswered.failure}.",
                ),
            )
        }
    val pairs = found.split('\u0000').filter { it.isNotEmpty() }
    val configured = pairs.mapNotNull { judgeSetting(it, push) }
    val settings = pairs.map { it.substringBefore('\n') to it.substringAfter('\n', "") }
    val disabled =
        configured.filterIsInstance<Verdict.Exempted>().find { !enabled(it.write) }?.let { exempted ->
            Verdict.Deny(notEnabled(write = exempted.write, because = exempted.reason))
        }
    val forced = push.forced || configured.any { it is Verdict.Exempted && it.write == FORCED_WRITE }
    val destination =
        configured.find { it is Verdict.Deny }
            ?: disabled
            ?: checkDestination(push = push, pairs = settings, directory = directory, forced = forced)
    val denial =
        destination?.takeIf { it is Verdict.Deny }
            ?: checkSentCommits(push, settings, directory)
            ?: checkAccess(push = push, pairs = settings, directory = directory, access = access)
    val branch = if (destination == null) branchVerdict(push, configured) else null
    return denial?.let(::listOf) ?: (configured + listOfNotNull(destination, branch, tagVerdict(push)))
}

private val FORCED_WRITE = Write.FORCE_PUSH_NON_DEFAULT_BRANCH

private fun branchVerdict(
    push: Push,
    configured: List<Verdict>,
) = when {
    !push.sendsBranches -> {
        null
    }

    configured.any { it is Verdict.Exempted && it.write == Write.FORCE_PUSH_NON_DEFAULT_BRANCH } -> {
        null
    }

    push.forced -> {
        forcedPush("`git push` would be forced")
    }

    else -> {
        Verdict.Exempted(Write.PUSH_NON_DEFAULT_BRANCH, "`git push` would push a non-default branch.")
    }
}

private fun judgeSetting(
    setting: String,
    push: Push,
): Verdict? {
    val key = setting.substringBefore('\n')
    val value = if ('\n' in setting) setting.substringAfter('\n') else null
    return checkFollowedTags(key, value, push) ?: if (push.bare) checkPushDefault(key, value.orEmpty()) else null
}

private fun checkPushDefault(
    key: String,
    shown: String,
) = when {
    key.startsWith("remote.") && key.endsWith(".push") && !reachesABranch(shown) -> {
        Verdict.Deny(
            "`git push` names nothing to push, and $key in the git configuration makes that $shown, which does not " +
                "surely reach a branch. Name what to push, as in $PUSH_COMMAND.",
        )
    }

    key.startsWith("remote.") && key.endsWith(".push") && shown.startsWith('+') -> {
        forcedPush(
            "`git push` names nothing to push, and $key in the git configuration makes that $shown, which is " +
                "forced",
        )
    }

    key.startsWith("branch.") && key.endsWith(".merge") && !shown.startsWith(BRANCH_REF) -> {
        Verdict.Deny(
            "`git push` names nothing to push, and $key in the git configuration points at $shown, which is not a " +
                "branch. Name what to push, as in $PUSH_COMMAND.",
        )
    }

    else -> {
        null
    }
}
