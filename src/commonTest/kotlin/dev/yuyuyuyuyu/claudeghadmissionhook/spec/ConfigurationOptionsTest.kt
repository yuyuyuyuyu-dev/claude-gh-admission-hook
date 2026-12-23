package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigurationOptionsTest {
    @Test
    fun `should let push under branch be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.branch]
                push = "$rule"
                """
            },
            repository = InitialRepository.ON_THE_DEFAULT_BRANCH,
            command = "git push -u origin refs/heads/main",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let push-non-default under branch be set to allow or ask or deny or inherit from push`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.branch]
                push = "deny"
                push-non-default = "$rule"
                """
            },
            repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH,
            command = "git push -u origin refs/heads/feature/x",
            expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT,
        )
    }

    @Test
    fun `should let force-push under branch be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.branch]
                force-push = "$rule"
                """
            },
            repository = InitialRepository.ON_THE_DEFAULT_BRANCH,
            command = "git push --force-with-lease -u origin refs/heads/main",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let force-push-non-default under branch be set to allow or ask or deny or inherit from force-push`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.branch]
                force-push = "deny"
                force-push-non-default = "$rule"
                """
            },
            repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH,
            command = "git push --force-with-lease -u origin refs/heads/feature/x",
            expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT,
        )
    }

    @Test
    fun `should let push under tag be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.tag]
                push = "$rule"
                """
            },
            repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH,
            arrange = { git("tag", "v1.0.0") },
            command = "git push origin refs/tags/v1.0.0",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let create under pull-request be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.pull-request]
                create = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY) },
            command = "gh pr create -R github.com/owner/repo --title x --body y",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let create-draft under pull-request be set to allow or ask or deny or inherit from create`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.pull-request]
                create = "deny"
                create-draft = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY) },
            command = "gh pr create -R github.com/owner/repo --draft --title x --body y",
            expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT,
        )
    }

    @Test
    fun `should let edit under pull-request be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.pull-request]
                edit = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW) },
            command = "gh pr edit 5 -R github.com/owner/repo --body z",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let edit-draft under pull-request be set to allow or ask or deny or inherit from edit`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.pull-request]
                edit = "deny"
                edit-draft = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST) },
            command = "gh pr edit 5 -R github.com/owner/repo --body z",
            expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT,
        )
    }

    @Test
    fun `should let create under release be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.release]
                create = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY) },
            command = "gh release create v1.0.0 -R github.com/owner/repo --title x --notes y",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let create-draft under release be set to allow or ask or deny or inherit from create`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.release]
                create = "deny"
                create-draft = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY) },
            command = "gh release create v1.0.0 -R github.com/owner/repo --draft --title x --notes y",
            expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT,
        )
    }

    @Test
    fun `should let edit under release be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.release]
                edit = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WITH_A_PUBLISHED_RELEASE) },
            command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let edit-draft under release be set to allow or ask or deny or inherit from edit`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.release]
                edit = "deny"
                edit-draft = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE) },
            command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x",
            expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT,
        )
    }

    @Test
    fun `should let re-run under actions be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [github.repository.actions]
                re-run = "$rule"
                """
            },
            arrange = { gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY) },
            command = "gh run rerun 123 -R github.com/owner/repo",
            expected = DECISION_FOR_EACH_RULE,
        )
    }

    @Test
    fun `should let access under repository be set to own or writable or any`() {
        assertDecisions(
            configuration = { access ->
                """
                [github.repository]
                access = "$access"

                [github.repository.pull-request]
                create-draft = "allow"
                """
            },
            arrange = { gitHub(answers = GITHUB_WHERE_THE_USER_CANNOT_WRITE_TO_THE_REPOSITORY_OF_ANOTHER_USER) },
            command = "gh pr create -R github.com/another-user/repo --draft --title x --body y",
            expected = DECISION_FOR_EACH_ACCESS,
        )
    }

    @Test
    fun `should let write-configuration under hook be set to allow or ask or deny`() {
        assertDecisions(
            configuration = { rule ->
                """
                [hook]
                write-configuration = "$rule"
                """
            },
            input = {
                """{"cwd":"$root","tool_name":"Edit","tool_input":""" +
                    """{"file_path":"$root/home/.config/claude-gh-admission-hook/config.toml",""" +
                    """"old_string":"allow","new_string":"ask"}}"""
            },
            expected = DECISION_FOR_EACH_RULE,
        )
    }
}

private fun assertDecisions(
    configuration: (value: String) -> String,
    repository: InitialRepository = InitialRepository.NONE,
    arrange: Sandbox.() -> Unit = {},
    command: String,
    expected: Map<String, String?>,
) {
    assertDecisions(
        configuration = configuration,
        repository = repository,
        arrange = arrange,
        input = {
            val workingDirectory = if (repository == InitialRepository.NONE) root else repositoryPath
            """{"cwd":"$workingDirectory","tool_name":"Bash","tool_input":{"command":"$command"}}"""
        },
        expected = expected,
    )
}

private fun assertDecisions(
    configuration: (value: String) -> String,
    repository: InitialRepository = InitialRepository.NONE,
    arrange: Sandbox.() -> Unit = {},
    input: Sandbox.() -> String,
    expected: Map<String, String?>,
) {
    Sandbox(repository = repository).use { sandbox ->
        sandbox.arrange()

        val decisions =
            expected.keys.associateWith { value ->
                sandbox.configure(configuration = configuration(value).trimIndent())
                permissionDecisionIn(output = respond(input = sandbox.input().encodeToByteArray()))
            }

        assertEquals(expected = expected, actual = decisions)
    }
}

private val DECISION_FOR_EACH_RULE = mapOf("allow" to null, "ask" to "ask", "deny" to "deny")

private val DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT = DECISION_FOR_EACH_RULE + ("inherit" to "deny")

private val DECISION_FOR_EACH_ACCESS = mapOf("own" to "deny", "writable" to "deny", "any" to null)

private const val QUERY_ABOUT_THE_REPOSITORY_OF_ANOTHER_USER =
    "api --hostname github.com graphql * owner=another-user -f name=repo --jq"
private const val PERMISSION_QUERY = "$QUERY_ABOUT_THE_REPOSITORY_OF_ANOTHER_USER .data.repository.viewerPermission"
private const val OWNER_QUERY = "$QUERY_ABOUT_THE_REPOSITORY_OF_ANOTHER_USER .data.viewer.login *"

private val GITHUB_WHERE_THE_USER_CANNOT_WRITE_TO_THE_REPOSITORY_OF_ANOTHER_USER =
    listOf(
        GitHubAnswer(arguments = PERMISSION_QUERY, output = "READ\n"),
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner another-user\n"),
    )

private val GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY =
    listOf(
        GitHubAnswer(arguments = "*", output = "owner owner\n"),
    )

private val GITHUB_WITH_A_DRAFT_PULL_REQUEST =
    listOf(
        GitHubAnswer(arguments = "pr *", output = "OPEN true\n"),
        GitHubAnswer(arguments = "*", output = "owner owner\n"),
    )

private val GITHUB_WITH_A_DRAFT_RELEASE =
    listOf(
        GitHubAnswer(arguments = "release *", output = "true\n"),
        GitHubAnswer(arguments = "api --hostname github.com graphql *", output = "owner owner\n"),
        GitHubAnswer(arguments = "api *", output = "HTTP/2.0 404 Not Found\n"),
    )

private val GITHUB_WITH_A_PUBLISHED_RELEASE =
    listOf(
        GitHubAnswer(arguments = "release *", output = "false\n"),
        GitHubAnswer(arguments = "api --hostname github.com graphql *", output = "owner owner\n"),
        GitHubAnswer(arguments = "api *", output = "HTTP/2.0 404 Not Found\n"),
    )

private val GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW =
    listOf(
        GitHubAnswer(arguments = "pr *", output = "OPEN false\n"),
        GitHubAnswer(arguments = "*", output = "owner owner\n"),
    )
