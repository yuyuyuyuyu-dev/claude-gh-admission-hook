package dev.yuyuyuyuyu.claudeghadmissionhook

sealed interface Verdict {
    class Deny(
        val reason: String,
    ) : Verdict

    class Writes(
        val write: Write,
        val verdict: Verdict?,
        val because: String? = null,
    ) : Verdict

    class Exempted(
        val write: Write,
        val reason: String,
    ) : Verdict

    class AskIfAccessible(
        val repository: Repository?,
        val command: String,
        val hint: String,
        val then: List<Verdict>,
    ) : Verdict

    class AskIfDraftPullRequest(
        val pullRequest: PullRequest,
    ) : Verdict

    class AskIfDraftRelease(
        val release: Release,
    ) : Verdict

    class PassIfPushLeavesTags(
        val push: Push,
    ) : Verdict

    class PassIfNotAlias(
        val alias: Alias,
    ) : Verdict

    class Unsettling(
        val what: String,
    ) : Verdict

    class AddsCommits(
        val what: String,
    ) : Verdict
}

fun denies(verdict: Verdict?): Boolean =
    when (verdict) {
        is Verdict.Deny -> true
        is Verdict.Writes -> denies(verdict.verdict)
        else -> false
    }

fun Verdict.withDenial(reason: String): Verdict =
    when (this) {
        is Verdict.Deny -> Verdict.Deny(reason)
        is Verdict.Writes -> Verdict.Writes(write, verdict?.withDenial(reason), because)
        else -> this
    }
