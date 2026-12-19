package dev.yuyuyuyuyu.claudeghadmissionhook

private val UNTAGGED = Regex("""^untagged-[0-9a-f]+\z""")

class Release(
    val repository: Repository,
    val tag: String,
)

fun judge(release: Release): Verdict {
    val repository = release.repository
    val tag = release.tag
    val judged =
        try {
            if (isDraft(release)) {
                judgeTwin(release)
            } else {
                Verdict.Exempted(
                    Write.EDIT_RELEASE,
                    "Release $tag in $repository is published." + draftsSharing(release),
                )
            }
        } catch (unanswered: Unanswered) {
            Verdict.Deny(
                "`gh release edit` is let through only after this hook has looked up whether the release is a " +
                    "draft, and whether $tag in $repository is one could not be found out: `gh release view` " +
                    "${unanswered.failure}. Check the tag and the repository, and that gh is signed in to " +
                    "${repository.host}.",
            )
        }
    return if (judged is Verdict.Exempted) {
        Verdict.AskIfAccessible(repository = repository, command = "gh release edit", hint = "", then = listOf(judged))
    } else {
        judged
    }
}

private fun judgeTwin(release: Release): Verdict {
    val repository = release.repository
    val tag = release.tag
    return try {
        if (hasPublishedTwin(release)) {
            Verdict.Exempted(
                Write.EDIT_RELEASE,
                "$repository holds a draft release with the tag $tag and a published release with the same " +
                    "tag, and `gh release edit $tag` could pick either of them." + draftsSharing(release),
            )
        } else {
            Verdict.Exempted(
                Write.EDIT_DRAFT_RELEASE,
                "Release $tag in $repository is a draft, and no published release shares its tag.",
            )
        }
    } catch (unanswered: Unanswered) {
        Verdict.Deny(
            "Release $tag in $repository is a draft, but whether a published release shares its tag could not " +
                "be found out: `gh api` ${unanswered.failure}. If one does, `gh release edit` could pick it " +
                "instead, so the edit is not let through.",
        )
    }
}

private fun draftsSharing(release: Release): String {
    val repository = release.repository
    val names =
        try {
            ask(
                listOf(
                    "api",
                    "--hostname",
                    repository.host,
                    "--paginate",
                    "--jq",
                    ".[] | select(.draft and .tag_name == \"${release.tag}\") | .html_url",
                    "repos/${repository.owner}/${repository.name}/releases",
                ),
            ).takeIf { it.status == 0 }
                ?.stdout
                ?.split('\n')
                ?.map { it.trimWhiteSpace().substringAfterLast('/') }
                ?.filter { UNTAGGED.containsMatchIn(it) }
                .orEmpty()
        } catch (_: Unanswered) {
            emptyList()
        }
    return when (names.size) {
        0 -> {
            ""
        }

        1 -> {
            " While a release is a draft, GitHub also knows it by a name of its own, and the draft with " +
                "the tag ${release.tag} goes by ${names[0]}. To edit that draft, " +
                "name it that way: here that is `gh release edit ${names[0]} -R $repository`, with the other " +
                "arguments as they are."
        }

        else -> {
            " While a release is a draft, GitHub also knows it by a name of its own, and the drafts with " +
                "the tag ${release.tag} go by ${names.joinToString(", ")}. " +
                "To edit one of those drafts, name it that way, as in " +
                "`gh release edit ${names[0]} -R $repository`, with the other arguments as they are."
        }
    }
}

private fun isDraft(release: Release): Boolean {
    val answer =
        ask(
            listOf(
                "release",
                "view",
                "--repo",
                release.repository.toString(),
                "--json",
                "isDraft",
                "--jq",
                ".isDraft",
                "--",
                release.tag,
            ),
        )
    return when (answer.stdout.trimWhiteSpace()) {
        "true" -> true
        "false" -> false
        else -> throw Unanswered(answer.failure())
    }
}

private fun hasPublishedTwin(release: Release): Boolean {
    val repository = release.repository
    val endpoint = "repos/${repository.owner}/${repository.name}/releases/tags/${release.tag.replace("/", "%2F")}"
    val answer = ask(listOf("api", "--hostname", repository.host, "--include", "--jq", ".draft", endpoint))
    val lines =
        answer.stdout
            .split('\n')
            .map { it.trimWhiteSpace() }
            .filter { it.isNotEmpty() }
    val status =
        lines
            .firstOrNull()
            ?.split(Regex("""[$WHITE_SPACE]+"""))
            ?.getOrNull(1)
    return when (if (status == "200") lines.last() else status) {
        "404", "true" -> false
        "false" -> true
        else -> throw Unanswered(answer.failure())
    }
}
