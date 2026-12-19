package dev.yuyuyuyuyu.claudeghadmissionhook

private const val STATE_AND_DRAFT = """"\(.state) \(.isDraft)""""

class PullRequest(
    val repository: Repository,
    val number: String,
)

fun judge(pullRequest: PullRequest): Verdict {
    val repository = pullRequest.repository
    val number = pullRequest.number
    val state =
        try {
            stateOf(pullRequest)
        } catch (unanswered: Unanswered) {
            return Verdict.Deny(
                "`gh pr edit` is let through only after this hook has looked up whether the pull request is a " +
                    "draft, and whether $number in $repository is one could not be found out: `gh pr view` " +
                    "${unanswered.failure}. Check the number and the repository, and that gh is signed in to " +
                    "${repository.host}.",
            )
        }
    val exempted =
        if (state == null) {
            Verdict.Exempted(Write.EDIT_DRAFT_PULL_REQUEST, "Pull request $number in $repository is an open draft.")
        } else {
            Verdict.Exempted(Write.EDIT_PULL_REQUEST, "Pull request $number in $repository is $state.")
        }
    return Verdict.AskIfAccessible(repository = repository, command = "gh pr edit", hint = "", then = listOf(exempted))
}

private fun stateOf(pullRequest: PullRequest): String? {
    val answer =
        ask(
            listOf(
                "pr",
                "view",
                "--repo",
                pullRequest.repository.toString(),
                "--json",
                "isDraft,state",
                "--jq",
                STATE_AND_DRAFT,
                "--",
                pullRequest.number,
            ),
        )
    return when (answer.stdout.trimWhiteSpace()) {
        "OPEN true" -> null
        "OPEN false" -> "ready for review"
        "CLOSED true", "CLOSED false" -> "closed"
        "MERGED true", "MERGED false" -> "merged"
        else -> throw Unanswered(answer.failure())
    }
}
