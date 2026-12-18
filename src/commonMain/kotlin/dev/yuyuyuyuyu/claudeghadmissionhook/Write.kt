package dev.yuyuyuyuyu.claudeghadmissionhook

enum class Write(
    val key: List<String>,
    val action: String,
    val exception: String?,
    val whenUnlisted: Rule = Rule.DENY,
) {
    PUSH_TO_NON_DEFAULT_BRANCH(
        key = listOf("git", "pushToNonDefaultBranch"),
        action = "push a branch",
        exception = "pushing a non-default branch, as in $PUSH_COMMAND",
    ),
    FORCE_PUSH_TO_NON_DEFAULT_BRANCH(
        key = listOf("git", "forcePushToNonDefaultBranch"),
        action = "force-push a branch",
        exception =
            "force-pushing a non-default branch, as after `git commit --amend`, as in " +
                "`git push --force-with-lease -u origin refs/heads/NON-DEFAULT-BRANCH`",
    ),
    PUSH_TAG(
        key = listOf("git", "pushTag"),
        action = "push a tag",
        exception = "pushing a tag that the remote does not have yet, as in $TAG_PUSH_COMMAND",
    ),
    CREATE_DRAFT_PULL_REQUEST(
        key = listOf("pr", "createDraft"),
        action = "create a pull request",
        exception =
            "creating a draft pull request in a repository the user owns, as in " +
                "`gh pr create -R HOST/OWNER/REPO --draft --title TITLE` where OWNER is the user",
    ),
    EDIT_DRAFT_PULL_REQUEST(
        key = listOf("pr", "editDraft"),
        action = "edit a pull request",
        exception =
            "editing a draft pull request in a repository the user owns, as in " +
                "`gh pr edit NUMBER -R HOST/OWNER/REPO --body BODY` where OWNER is the user and NUMBER is an open " +
                "draft pull request",
    ),
    CREATE_DRAFT_RELEASE(
        key = listOf("release", "createDraft"),
        action = "create a release",
        exception = "creating a draft release, as in `gh release create TAG --draft --title TITLE`",
    ),
    EDIT_DRAFT_RELEASE(
        key = listOf("release", "editDraft"),
        action = "edit a release",
        exception =
            "editing a draft release, as in `gh release edit TAG -R HOST/OWNER/REPO --notes NOTES` where TAG is " +
                "the tag the draft release was created with",
    ),
    WRITE_CONFIGURATION(
        key = listOf("hook", "writeConfiguration"),
        action = "change the configuration of this hook",
        exception = null,
        whenUnlisted = Rule.ASK,
    ),
}
