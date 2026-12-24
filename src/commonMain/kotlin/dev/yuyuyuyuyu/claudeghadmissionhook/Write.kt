package dev.yuyuyuyuyu.claudeghadmissionhook

private val BRANCH = listOf("github", "repository", "branch")
private val TAG = listOf("github", "repository", "tag")
private val PULL_REQUEST = listOf("github", "repository", "pull-request")
private val RELEASE = listOf("github", "repository", "release")
private val ACTIONS = listOf("github", "repository", "actions")

enum class Write(
    val key: List<String>,
    val action: String,
    val exception: String?,
    val follows: Write? = null,
    val instead: String? = null,
    val whenUnlisted: Policy = Policy.DENY,
) {
    PUSH_BRANCH(
        key = BRANCH + "push",
        action = "push to the default branch",
        exception = "pushing any branch, the default branch included, as in `git push origin refs/heads/BRANCH`",
    ),
    PUSH_NON_DEFAULT_BRANCH(
        key = BRANCH + "push-non-default",
        action = "push a branch",
        exception = "pushing a non-default branch, as in $PUSH_COMMAND",
        follows = PUSH_BRANCH,
        instead =
            "Pushing a non-default branch is enabled instead: create one with `git switch -c NON-DEFAULT-BRANCH`, " +
                "and push it with $PUSH_COMMAND.",
    ),
    FORCE_PUSH_BRANCH(
        key = BRANCH + "force-push",
        action = "force-push the default branch",
        exception =
            "force-pushing any branch, the default branch included, as in " +
                "`git push --force-with-lease origin refs/heads/BRANCH`",
    ),
    FORCE_PUSH_NON_DEFAULT_BRANCH(
        key = BRANCH + "force-push-non-default",
        action = "force-push a branch",
        exception =
            "force-pushing a non-default branch, as after `git commit --amend`, as in " +
                "`git push --force-with-lease -u origin refs/heads/NON-DEFAULT-BRANCH`",
        follows = FORCE_PUSH_BRANCH,
        instead = "Force-pushing a non-default branch is enabled instead.",
    ),
    PUSH_TAG(
        key = TAG + "push",
        action = "push a tag",
        exception = "pushing a tag that the remote does not have yet, as in $TAG_PUSH_COMMAND",
    ),
    CREATE_PULL_REQUEST(
        key = PULL_REQUEST + "create",
        action = "create a pull request that is ready for review",
        exception = "creating a pull request, as in `gh pr create -R HOST/OWNER/REPO --title TITLE`",
    ),
    CREATE_DRAFT_PULL_REQUEST(
        key = PULL_REQUEST + "create-draft",
        action = "create a draft pull request",
        exception = "creating a draft pull request, as in `gh pr create -R HOST/OWNER/REPO --draft --title TITLE`",
        follows = CREATE_PULL_REQUEST,
        instead =
            "Creating a draft pull request is enabled instead: pass --draft, and leave marking it as ready to the " +
                "user.",
    ),
    EDIT_PULL_REQUEST(
        key = PULL_REQUEST + "edit",
        action = "edit a pull request that is not an open draft",
        exception = "editing a pull request, as in `gh pr edit NUMBER -R HOST/OWNER/REPO --body BODY`",
    ),
    EDIT_DRAFT_PULL_REQUEST(
        key = PULL_REQUEST + "edit-draft",
        action = "edit a draft pull request",
        exception =
            "editing a draft pull request, as in `gh pr edit NUMBER -R HOST/OWNER/REPO --body BODY` where NUMBER " +
                "is an open draft pull request",
        follows = EDIT_PULL_REQUEST,
    ),
    CREATE_RELEASE(
        key = RELEASE + "create",
        action = "publish a release",
        exception = "creating a published release, as in `gh release create TAG -R HOST/OWNER/REPO --title TITLE`",
    ),
    CREATE_DRAFT_RELEASE(
        key = RELEASE + "create-draft",
        action = "create a draft release",
        exception = "creating a draft release, as in `gh release create TAG -R HOST/OWNER/REPO --draft --title TITLE`",
        follows = CREATE_RELEASE,
        instead = "Creating a draft release is enabled instead: pass --draft, and leave publishing it to the user.",
    ),
    EDIT_RELEASE(
        key = RELEASE + "edit",
        action = "edit a published release",
        exception = "editing a release, as in `gh release edit TAG -R HOST/OWNER/REPO --notes NOTES`",
    ),
    EDIT_DRAFT_RELEASE(
        key = RELEASE + "edit-draft",
        action = "edit a draft release",
        exception =
            "editing a draft release, as in `gh release edit TAG -R HOST/OWNER/REPO --notes NOTES` where TAG is " +
                "the tag the draft release was created with",
        follows = EDIT_RELEASE,
    ),
    RE_RUN_WORKFLOW_RUN(
        key = ACTIONS + "re-run",
        action = "re-run a workflow run",
        exception = "re-running a workflow run, as in `gh run rerun RUN-ID -R HOST/OWNER/REPO`",
    ),
    WRITE_CONFIGURATION(
        key = listOf("hook", "write-configuration"),
        action = "change the configuration of this hook",
        exception = null,
        whenUnlisted = Policy.ASK,
    ),
}
