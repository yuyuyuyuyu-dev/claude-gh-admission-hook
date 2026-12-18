package dev.yuyuyuyuyu.claudeghadmissionhook

private const val HOST = """([A-Za-z0-9.-]+)"""
private const val OWNER_AND_NAME = """([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+?)(?:\.git)?/?\z"""
private val REMOTE_URLS =
    listOf(
        Regex("""^https?://(?:[^@/]+@)?$HOST(?::[0-9]+)?/$OWNER_AND_NAME"""),
        Regex("""^ssh://(?:[^@/]+@)?$HOST(?::[0-9]+)?/$OWNER_AND_NAME"""),
        Regex("""^(?:[^@/:]+@)?$HOST:$OWNER_AND_NAME"""),
    )
private val LOCAL_PREFIXES = listOf("/", ".", "~", "file:")

fun checkAccess(
    push: Push,
    pairs: List<Pair<String, String>>,
    directory: String?,
    access: Access,
): Verdict? {
    if (access == Access.ANY) return null
    return try {
        val remote = push.remote ?: remoteOf(Settings(pairs), currentBranch(push, directory))
        if (isPath(remote)) null else judgeRemote(push = push, remote = remote, directory = directory, access = access)
    } catch (unanswered: Unanswered) {
        Verdict.Deny(
            "`git push` is let through only after this hook has found out which repository it would push to, " +
                "and that could not be done: `git` ${unanswered.failure}.",
        )
    }
}

private fun judgeRemote(
    push: Push,
    remote: String,
    directory: String?,
    access: Access,
): Verdict? {
    val answer = run("git", push.globals + listOf("remote", "get-url", "--push", "--all", remote), directory)
    if (answer.status != 0) {
        return Verdict.Deny(
            "`git push` would push to $remote, which is not a remote set up in git, so which repository it would " +
                "reach cannot be told, and the user lets writes through only in ${access.reach}. Push to a remote " +
                "that is set up in git, as in $PUSH_COMMAND.",
        )
    }
    val urls =
        answer.stdout
            .split('\n')
            .map { it.removeSuffix("\r").trimWhiteSpace() }
            .filter { it.isNotEmpty() && !isLocal(it) }
    return urls.firstNotNullOfOrNull { url ->
        val repository =
            repositoryAt(url) ?: return@firstNotNullOfOrNull Verdict.Deny(
                "`git push` would push to $url, which this hook cannot read as a repository on a GitHub host, and " +
                    "the user lets writes through only in ${access.reach}. Ask the user to push.",
            )
        judgeAccess(repository = repository, command = "git push", access = access)
    }
}

private fun isPath(location: String) = LOCAL_PREFIXES.any { location.startsWith(it) }

private fun isLocal(url: String) = isPath(url) || ':' !in url

private fun repositoryAt(url: String): Repository? {
    val (host, owner, name) = REMOTE_URLS.firstNotNullOfOrNull { it.find(url) }?.destructured ?: return null
    return Repository(host = host, owner = owner, name = name)
}
