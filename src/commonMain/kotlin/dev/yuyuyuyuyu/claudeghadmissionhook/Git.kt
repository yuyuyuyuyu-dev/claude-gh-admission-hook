package dev.yuyuyuyuyu.claudeghadmissionhook

private val GLOBAL_VALUE_FLAGS =
    listOf(
        "-C",
        "-c",
        "--git-dir",
        "--work-tree",
        "--namespace",
        "--exec-path",
        "--super-prefix",
        "--config-env",
        "--attr-source",
    )

private val PUSH_PLUMBING = listOf("send-pack", "http-push")

class Invocation(
    val globals: List<Token>,
    val name: String,
    val rest: List<Token>,
)

private sealed interface Found {
    class Command(
        val invocation: Invocation,
    ) : Found

    object Nothing : Found

    class Undeterminable(
        val token: Token,
    ) : Found
}

private fun subcommand(args: List<Token>): Found {
    var index = 0
    var found: Found? = null
    while (found == null && index < args.size) {
        val token = args[index]
        val value = token.value
        found =
            when {
                !literal(token) -> Found.Undeterminable(token)
                value in GLOBAL_VALUE_FLAGS -> args.getOrNull(index + 1)?.takeIf(::splits)?.let(Found::Undeterminable)
                value.startsWith('-') -> null
                else -> Found.Command(Invocation(args.subList(0, index), value, args.subList(index + 1, args.size)))
            }
        index += if (value in GLOBAL_VALUE_FLAGS) 2 else 1
    }
    return found ?: Found.Nothing
}

fun checkGit(
    args: List<Token>,
    aliases: Boolean,
): Verdict? =
    when (val found = subcommand(args)) {
        is Found.Command -> {
            checkInvocation(found.invocation, aliases)
        }

        Found.Nothing -> {
            null
        }

        is Found.Undeterminable -> {
            Verdict.Deny(
                "${shown(found.token)} comes before the end of the git subcommand and contains a shell expansion " +
                    "or pattern, so which subcommand git would run cannot be determined. Quote it if it is the " +
                    "value of a flag, and write the subcommand out literally.",
            )
        }
    }

private fun checkInvocation(
    invocation: Invocation,
    aliases: Boolean,
): Verdict? {
    val name = invocation.name
    val rest = invocation.rest
    return when (name) {
        "push" -> {
            checkPush(invocation.globals, rest)
        }

        "config" -> {
            checkConfig(rest)
        }

        "remote" -> {
            checkRemote(rest)
        }

        in PUSH_PLUMBING -> {
            Verdict.Deny(
                "`git $name` sends refs to a remote the way `git push` does, and this hook only reads `git push`, " +
                    "so it cannot be shown which refs it would change there. Use `git push`.",
            )
        }

        else -> {
            checkBranchChanges(name, rest) ?: if (aliases) checkAlias(invocation) else null
        }
    }
}
