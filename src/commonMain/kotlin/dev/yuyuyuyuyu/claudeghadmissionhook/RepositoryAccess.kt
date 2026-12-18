package dev.yuyuyuyuyu.claudeghadmissionhook

private const val OWNERS =
    "query(\$owner: String!, \$name: String!) { viewer { login } " +
        "repository(owner: \$owner, name: \$name) { owner { login } } }"
private const val VIEWER_AND_OWNER = """.data.viewer.login + " " + .data.repository.owner.login"""
private const val PERMISSION =
    "query(\$owner: String!, \$name: String!) { repository(owner: \$owner, name: \$name) { viewerPermission } }"
private const val VIEWER_PERMISSION = ".data.repository.viewerPermission"
private val WRITING_PERMISSIONS = listOf("ADMIN", "MAINTAIN", "WRITE")
private val OTHER_PERMISSIONS = listOf("TRIAGE", "READ", "null", "")

fun judgeAccess(
    repository: Repository,
    command: String,
    access: Access,
): Verdict.Deny? =
    try {
        when (access) {
            Access.ANY -> null
            Access.OWN -> judgeOwnership(repository, command)
            Access.WRITABLE -> judgePermission(repository, command)
        }
    } catch (unanswered: Unanswered) {
        Verdict.Deny(
            "`$command` is only let through in ${access.reach}, and whether $repository is one could not be found " +
                "out: `gh api graphql` ${unanswered.failure}. Check the repository, and that gh is signed in to " +
                "${repository.host}.",
        )
    }

private fun judgeOwnership(
    repository: Repository,
    command: String,
): Verdict.Deny? {
    val logins = graphql(repository, query = OWNERS, jq = VIEWER_AND_OWNER).split(' ')
    if (logins.size != 2 || logins.any { it.isEmpty() }) throw Unanswered("answered in a way this hook does not read")
    val (viewer, owner) = logins
    return if (viewer.equals(owner, ignoreCase = true)) {
        null
    } else {
        Verdict.Deny(
            "$repository is owned by $owner, not by $viewer, whom gh is signed in as on ${repository.host}. " +
                "`$command` is only let through in ${Access.OWN.reach}. Writing to any other repository, such as " +
                "the one a fork was made from, is for the user to do.",
        )
    }
}

private fun judgePermission(
    repository: Repository,
    command: String,
): Verdict.Deny? =
    when (val permission = graphql(repository, query = PERMISSION, jq = VIEWER_PERMISSION)) {
        in WRITING_PERMISSIONS -> {
            null
        }

        in OTHER_PERMISSIONS -> {
            Verdict.Deny(
                "The user cannot write to $repository as gh is signed in on ${repository.host}. `$command` is only " +
                    "let through in ${Access.WRITABLE.reach}. Writing to any other repository, such as the one a " +
                    "fork was made from, is for the user to do.",
            )
        }

        else -> {
            throw Unanswered("answered $permission, which this hook does not read")
        }
    }

private fun graphql(
    repository: Repository,
    query: String,
    jq: String,
): String {
    val answer =
        ask(
            listOf(
                "api",
                "--hostname",
                repository.host,
                "graphql",
                "-f",
                "query=$query",
                "-f",
                "owner=${repository.owner}",
                "-f",
                "name=${repository.name}",
                "--jq",
                jq,
            ),
        )
    if (answer.status != 0) throw Unanswered(answer.failure())
    return answer.stdout.trimWhiteSpace()
}
