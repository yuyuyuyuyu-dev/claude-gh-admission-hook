package dev.yuyuyuyuyu.claudeghadmissionhook

private val PUSH_FOLLOW_TAGS_FLAGS = listOf("--follow-tags")
private val PUSH_DELETE_FLAGS = listOf("--delete")
private val PUSH_PRUNE_FLAGS = listOf("--prune")
private val FALSE_VALUES = listOf("false", "no", "off", "")

fun whyTagsAreSent(
    rest: List<Token>,
    refspecs: List<String>,
    everyTag: Boolean,
): String? {
    val named = refspecs.filter(::sendsATag)
    return when {
        everyTag -> {
            "`git push` was given --tags, which sends every tag to the remote."
        }

        named.isNotEmpty() -> {
            "`git push` names ${named.joinToString(", ")}, which reaches a tag on the remote."
        }

        matched(flagNames(rest), PUSH_FOLLOW_TAGS_FLAGS) != null -> {
            "`git push` was given --follow-tags, which sends tags to the remote along with the commits they point at."
        }

        else -> {
            null
        }
    }
}

fun checkTagPush(
    rest: List<Token>,
    push: Push,
): Verdict? {
    val tagRefspecs = push.refspecs.filter(::sendsATag)
    return when {
        (deletes(rest) && tagRefspecs.isNotEmpty()) || tagRefspecs.any { it.removePrefix("+").startsWith(':') } -> {
            Verdict.Deny(
                "`git push` would delete a tag on the remote, and this hook lets no tag on the remote be deleted. " +
                    "Ask the user to delete it.",
            )
        }

        push.forcesEveryRef || tagRefspecs.any { it.startsWith('+') } -> {
            Verdict.Deny(
                "`git push` would force tags onto the remote, so it could move a tag that is already there, and " +
                    "this hook lets no tag on the remote be moved. Push the tags without forcing, or ask the user " +
                    "to move the tag.",
            )
        }

        matched(flagNames(rest), PUSH_PRUNE_FLAGS) != null -> {
            Verdict.Deny(
                "`git push` was given --prune along with tags, so it could delete tags on the remote, and this " +
                    "hook lets no tag on the remote be deleted. Push the tags without --prune.",
            )
        }

        else -> {
            tagRefspecs.find { '*' in it && it != EVERY_TAG && it != "$EVERY_TAG:$EVERY_TAG" }?.let { refspec ->
                Verdict.Deny(
                    "`git push` names $refspec, a pattern of tags that this hook does not read. Name each tag in " +
                        "full, as in $TAG_PUSH_COMMAND, or send every tag with --tags.",
                )
            }
        }
    }
}

private fun deletes(rest: List<Token>) =
    matched(flagNames(rest), PUSH_DELETE_FLAGS) != null ||
        rest.map { it.value }.takeWhile { it != "--" }.any { value ->
            !value.startsWith("--") && value.startsWith('-') && 'd' in value.drop(1).substringBefore('o')
        }

fun sendsATag(given: String): Boolean {
    val refspec = given.removePrefix("+")
    return (if (':' in refspec) refspec.substringAfter(':') else refspec).startsWith(TAG_REF)
}

fun tagVerdict(push: Push) = push.whyTagsAreSent?.let { Verdict.Exempted(Write.PUSH_TAG, it) }

fun checkFollowedTags(
    key: String,
    value: String?,
    push: Push,
) = when {
    key == "push.followtags" && on(value) && push.forcesEveryRef -> {
        Verdict.Deny(
            "`git push` would be forced and would also send tags, because push.followTags is on in the git " +
                "configuration, so it could move a tag that is already on the remote, and this hook lets no tag on " +
                "the remote be moved. Push without forcing, or ask the user to push.",
        )
    }

    key == "push.followtags" && on(value) -> {
        Verdict.Exempted(
            Write.PUSH_TAG,
            "`git push` would also send tags, because push.followTags is on in the git configuration.",
        )
    }

    key.startsWith("remote.") && key.endsWith(".mirror") && on(value) -> {
        Verdict.Deny(
            "`git push` could mirror every ref, tags included, because $key is on in the git configuration. Ask " +
                "the user to push.",
        )
    }

    else -> {
        null
    }
}

private fun on(given: String?): Boolean {
    val value = given?.lowercase() ?: return true
    return value !in FALSE_VALUES && value.toLongOrNull() != 0L
}
