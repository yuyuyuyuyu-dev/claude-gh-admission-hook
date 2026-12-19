package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.GitHubAnswer

private const val OWNER_QUERY = "api --hostname github.com graphql * owner=owner -f name=repo --jq *"
private const val OWNER_QUERY_FOR_ANOTHER_USER =
    "api --hostname github.com graphql * owner=another-user -f name=repo --jq *"
private const val PULL_REQUEST_FIVE = "pr view *github.com/owner/repo* -- 5"
private const val PULL_REQUEST_FIVE_OF_ANOTHER_USER = "pr view *github.com/another-user/repo* -- 5"
private const val UNTAGGED = "untagged-0123456789abcdef0123"

private val NO_SUCH_PULL_REQUEST =
    GitHubAnswer(arguments = "*", error = "GraphQL: Could not resolve to a PullRequest.\n", exitCode = 1)
private val NO_SUCH_RELEASE = GitHubAnswer(arguments = "*", error = "release not found\n", exitCode = 1)
private val NOT_FOUND_BY_THE_API = GitHubAnswer(arguments = "api *", output = "HTTP/2.0 404 Not Found\n", exitCode = 1)

val GITHUB_THAT_DOES_NOT_ANSWER =
    listOf(
        GitHubAnswer(arguments = "*", delaySeconds = 60),
    )

val GITHUB_WHERE_ANOTHER_USER_OWNS_THE_REPOSITORY =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY_FOR_ANOTHER_USER, output = "owner another-user\n"),
        GitHubAnswer(arguments = "*", error = "GraphQL: Could not resolve to a Repository.\n", exitCode = 1),
    )

val GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = "*", error = "GraphQL: Could not resolve to a Repository.\n", exitCode = 1),
    )

val GITHUB_WITH_A_CLOSED_DRAFT_PULL_REQUEST =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = PULL_REQUEST_FIVE, output = "CLOSED true\n"),
        NO_SUCH_PULL_REQUEST,
    )

val GITHUB_WITH_A_DRAFT_AND_A_PUBLISHED_RELEASE_UNDER_ONE_TAG =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = "release view *github.com/owner/repo*v1.0.0*", output = "true\n"),
        GitHubAnswer(arguments = "release view *github.com/owner/repo*$UNTAGGED*", output = "true\n"),
        GitHubAnswer(
            arguments = "api *github.com*repos/owner/repo/releases/tags/v1.0.0*",
            output = foundByTheApi(body = "false"),
        ),
        GitHubAnswer(
            arguments = "api *github.com*repos/owner/repo/releases/tags/$UNTAGGED*",
            output = foundByTheApi(body = "true"),
        ),
        GitHubAnswer(
            arguments = "api *github.com*repos/owner/repo/releases",
            output = "https://github.com/owner/repo/releases/tag/$UNTAGGED\n",
        ),
        NOT_FOUND_BY_THE_API,
        NO_SUCH_RELEASE,
    )

val GITHUB_WITH_A_DRAFT_NAMED_UNTAGGED =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = "release view *github.com/owner/repo*$UNTAGGED*", output = "true\n"),
        GitHubAnswer(
            arguments = "api *github.com*repos/owner/repo/releases/tags/$UNTAGGED*",
            output = foundByTheApi(body = "true"),
        ),
        NOT_FOUND_BY_THE_API,
        NO_SUCH_RELEASE,
    )

val GITHUB_WITH_A_DRAFT_PULL_REQUEST =
    listOf(
        GitHubAnswer(arguments = PULL_REQUEST_FIVE, output = "OPEN true\n"),
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        NO_SUCH_PULL_REQUEST,
    )

val GITHUB_WITH_A_DRAFT_PULL_REQUEST_IN_ANOTHER_USERS_REPOSITORY =
    listOf(
        GitHubAnswer(arguments = PULL_REQUEST_FIVE_OF_ANOTHER_USER, output = "OPEN true\n"),
        GitHubAnswer(arguments = OWNER_QUERY_FOR_ANOTHER_USER, output = "owner another-user\n"),
        NO_SUCH_PULL_REQUEST,
    )

val GITHUB_WITH_A_DRAFT_RELEASE =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = "release view *github.com/owner/repo*v1.0.0*", output = "true\n"),
        NOT_FOUND_BY_THE_API,
        NO_SUCH_RELEASE,
    )

val GITHUB_WITH_A_PUBLISHED_RELEASE =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = "release view *github.com/owner/repo*v1.0.0*", output = "false\n"),
        NO_SUCH_RELEASE,
    )

val GITHUB_WITH_A_PUBLISHED_RELEASE_AND_A_DRAFT_UNDER_ITS_TAG =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = "release view *github.com/owner/repo*v1.0.0*", output = "false\n"),
        GitHubAnswer(arguments = "release view *github.com/owner/repo*$UNTAGGED*", output = "true\n"),
        GitHubAnswer(
            arguments = "api *github.com*repos/owner/repo/releases/tags/$UNTAGGED*",
            output = foundByTheApi(body = "true"),
        ),
        GitHubAnswer(
            arguments = "api *github.com*repos/owner/repo/releases",
            output = "https://github.com/owner/repo/releases/tag/$UNTAGGED\n",
        ),
        NOT_FOUND_BY_THE_API,
        NO_SUCH_RELEASE,
    )

val GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW =
    listOf(
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner owner\n"),
        GitHubAnswer(arguments = PULL_REQUEST_FIVE, output = "OPEN false\n"),
        NO_SUCH_PULL_REQUEST,
    )

private fun foundByTheApi(body: String) = listOf("HTTP/2.0 200 OK", "", body, "").joinToString(separator = "\n")
