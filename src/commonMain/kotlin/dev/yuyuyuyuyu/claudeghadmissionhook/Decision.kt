package dev.yuyuyuyuyu.claudeghadmissionhook

private const val ALIAS_DEPTH = 3
private const val READ_ONLY = " GitHub access is read-only under this hook: every write is denied"
private const val PERMANENT =
    " This is a permanent PreToolUse hook, not a transient failure: retrying the command, or rewording or " +
        "wrapping it to do the same thing, will not change the answer. Running the command the way this reason " +
        "says to, where it says so, is not such a rewording but what this hook asks for. Ask the user to run it " +
        "themselves if the write is genuinely needed. If the command only reads and this denial looks like a fault " +
        "in the hook, report that to the user instead of working around it."
private const val APPROVAL = " The user has chosen to approve each write like this one."

private class Denied(
    val reason: String,
    cause: Throwable? = null,
) : Exception(reason, cause)

class Decision(
    private val directory: String?,
    private val configuration: Configuration,
) {
    private var unsettling: String? = null
    private var addingCommits: String? = null
    private val pushes = mutableListOf<Push>()
    private val approvals = mutableListOf<Verdict>()

    fun make(verdicts: List<Verdict>): Pair<String, String>? =
        try {
            follow(verdicts)
            judgePushes()
            ask()
        } catch (denied: Denied) {
            "deny" to denied.reason + denialNote(configuration)
        }

    private fun follow(verdicts: List<Verdict>) {
        var aliases = verdicts.flatMap { file(it) }
        var rounds = 0
        while (aliases.isNotEmpty()) {
            unsettling?.let { throw Denied(stale(it)) }
            rounds += 1
            if (rounds > ALIAS_DEPTH) {
                throw Denied(
                    "A git alias in this command leads to more aliases than this hook follows, so what it " +
                        "would run cannot be determined.",
                )
            }
            aliases = aliases.flatMap { resolveOrDeny(it) }.flatMap { checkCommand(it, 0) }.flatMap { file(it) }
        }
    }

    private fun resolveOrDeny(alias: Alias) =
        try {
            resolve(alias, directory)
        } catch (unresolved: Unresolved) {
            throw Denied(unresolved.reason, unresolved)
        }

    private fun file(verdict: Verdict): List<Alias> =
        when (verdict) {
            is Verdict.Deny -> {
                throw Denied(verdict.reason)
            }

            is Verdict.Writes -> {
                if (!configuration.mayLetThrough(verdict.write)) enable(verdict.write, because = verdict.because)
                verdict.verdict?.let { file(it) }.orEmpty()
            }

            is Verdict.PassIfNotAlias -> {
                listOf(verdict.alias)
            }

            else -> {
                remember(verdict)
                emptyList()
            }
        }

    private fun remember(verdict: Verdict) {
        when (verdict) {
            is Verdict.Unsettling -> unsettling = unsettling ?: verdict.what
            is Verdict.AddsCommits -> addingCommits = addingCommits ?: verdict.what
            is Verdict.PassIfPushLeavesTags -> pushes += verdict.push
            else -> approvals += verdict
        }
    }

    private fun enable(
        write: Write,
        because: String?,
    ): Policy {
        val policy = configuration.policyFor(write)
        if (policy == Policy.DENY) {
            throw Denied(notEnabled(write = write, because = because, configuration = configuration))
        }
        return policy
    }

    private fun judgePushes() {
        val verdicts =
            blockedPushes()?.let { listOf(Verdict.Deny(it)) } ?: pushes.flatMap { push ->
                judge(
                    push = push,
                    directory = directory,
                    mayLetThrough = configuration::mayLetThrough,
                    access = configuration.access,
                )
            }
        verdicts.filterIsInstance<Verdict.Deny>().firstOrNull()?.let { throw Denied(it.reason) }
        approvals += verdicts
    }

    private fun blockedPushes() =
        if (pushes.isEmpty()) {
            null
        } else {
            unsettling?.let { stale(it) } ?: addingCommits?.let { unseen(it) }
        }

    private fun ask(): Pair<String, String>? {
        val reasons = mutableListOf<String>()
        for (settled in approvals.asSequence().flatMap(::settle)) {
            when (settled) {
                is Verdict.Deny -> {
                    throw Denied(settled.reason)
                }

                is Verdict.Exempted -> {
                    if (enable(settled.write, because = settled.reason) == Policy.ASK) reasons += settled.reason
                }

                else -> {
                    Unit
                }
            }
        }
        return if (reasons.isEmpty()) null else "ask" to reasons.distinct().joinToString(" ") + APPROVAL
    }

    private fun settle(approval: Verdict): List<Verdict> =
        when (approval) {
            is Verdict.AskIfAccessible -> {
                approval.then.filterIsInstance<Verdict.Exempted>().forEach { enable(it.write, because = it.reason) }
                checkAccess(approval)?.let(::listOf) ?: approval.then.flatMap(::settle)
            }

            is Verdict.AskIfDraftPullRequest -> {
                settle(judge(approval.pullRequest))
            }

            is Verdict.AskIfDraftRelease -> {
                settle(judge(approval.release))
            }

            else -> {
                listOf(approval)
            }
        }

    private fun checkAccess(approval: Verdict.AskIfAccessible): Verdict.Deny? {
        val access = configuration.access
        val repository = approval.repository
        return when {
            access == Access.ANY -> {
                null
            }

            repository == null -> {
                Verdict.Deny(
                    "`${approval.command}` is only let through in ${access.reach}, and this hook has to look up the " +
                        "very repository the command would write to, which it can only be sure of when the command " +
                        "names it in full. Left to itself, gh may pick another repository, such as the one a fork " +
                        "was made from. Name that repository in full: pass -R HOST/OWNER/REPO, for example " +
                        "-R github.com/OWNER/REPO." + approval.hint,
                )
            }

            else -> {
                judgeAccess(repository = repository, command = approval.command, access = access)
            }
        }
    }
}

fun notEnabled(
    write: Write,
    because: String?,
    configuration: Configuration? = null,
): String {
    val instead =
        configuration?.let { configured ->
            Write.entries.find { it.follows == write && it.instead != null && configured.policyFor(it) != Policy.DENY }
        }
    val denied = "This command would ${write.action}, a write the user has not enabled."
    return listOfNotNull(because, denied, instead?.instead).joinToString(" ")
}

private fun denialNote(configuration: Configuration): String {
    val enabled = configuration.enabled.mapNotNull { it.exception }
    val exceptions =
        if (enabled.isEmpty()) {
            ", and the user has enabled no exception."
        } else {
            ", and the only exceptions are the ones the user has enabled: " + enabled.joinToString("; ") + "."
        }
    val problem =
        configuration.problem?.let {
            " The configuration of this hook could not be used, because $it, so every write is denied until " +
                "the user fixes it. Tell the user."
        }
    val reach =
        if (enabled.isEmpty() || configuration.access == Access.ANY) {
            ""
        } else {
            " Each of them is let through only in ${configuration.access.reach}."
        }
    return READ_ONLY + exceptions + reach + problem.orEmpty() + PERMANENT
}

private fun stale(what: String) =
    "`git push` and git commands that may be aliases are let through only after this hook has looked at " +
        "the git configuration they would run under and the branch that is checked out, and this command " +
        "also $what, so either could be another one by the time they run. Run the git command in a call of " +
        "its own."

private fun unseen(what: String) =
    "`git push` is let through only after this hook has looked at the commits it would send, and this " +
        "command also $what, so those commits are not there yet when this hook looks. Run `git push` in a " +
        "call of its own."
