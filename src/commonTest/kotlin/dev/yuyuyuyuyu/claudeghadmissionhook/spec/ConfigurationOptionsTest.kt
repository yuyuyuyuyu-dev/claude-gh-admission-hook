package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigurationOptionsTest {
    @Test
    fun `should let push under branch be set to allow or ask or deny`() {
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.branch]
                    push = "$policy"
                    """
                },
                workingDirectory = sandbox.repositoryPath,
                command = "git push -u origin refs/heads/main",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let push-non-default under branch be set to allow or ask or deny or inherit from push`() {
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.branch]
                    push = "deny"
                    push-non-default = "$policy"
                    """
                },
                workingDirectory = sandbox.repositoryPath,
                command = "git push -u origin refs/heads/feature/x",
                expected = DECISION_FOR_EACH_POLICY_UNDER_A_DENIED_PARENT,
            )
        }
    }

    @Test
    fun `should let force-push under branch be set to allow or ask or deny`() {
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.branch]
                    force-push = "$policy"
                    """
                },
                workingDirectory = sandbox.repositoryPath,
                command = "git push --force-with-lease -u origin refs/heads/main",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let force-push-non-default under branch be set to allow or ask or deny or inherit from force-push`() {
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.branch]
                    force-push = "deny"
                    force-push-non-default = "$policy"
                    """
                },
                workingDirectory = sandbox.repositoryPath,
                command = "git push --force-with-lease -u origin refs/heads/feature/x",
                expected = DECISION_FOR_EACH_POLICY_UNDER_A_DENIED_PARENT,
            )
        }
    }

    @Test
    fun `should let push under tag be set to allow or ask or deny`() {
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.git("tag", "v1.0.0")

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.tag]
                    push = "$policy"
                    """
                },
                workingDirectory = sandbox.repositoryPath,
                command = "git push origin refs/tags/v1.0.0",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let create under pull-request be set to allow or ask or deny`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.pull-request]
                    create = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh pr create -R github.com/owner/repo --title x --body y",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let create-draft under pull-request be set to allow or ask or deny or inherit from create`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.pull-request]
                    create = "deny"
                    create-draft = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh pr create -R github.com/owner/repo --draft --title x --body y",
                expected = DECISION_FOR_EACH_POLICY_UNDER_A_DENIED_PARENT,
            )
        }
    }

    @Test
    fun `should let edit under pull-request be set to allow or ask or deny`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.pull-request]
                    edit = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh pr edit 5 -R github.com/owner/repo --body z",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let edit-draft under pull-request be set to allow or ask or deny or inherit from edit`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.pull-request]
                    edit = "deny"
                    edit-draft = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh pr edit 5 -R github.com/owner/repo --body z",
                expected = DECISION_FOR_EACH_POLICY_UNDER_A_DENIED_PARENT,
            )
        }
    }

    @Test
    fun `should let create under release be set to allow or ask or deny`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.release]
                    create = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh release create v1.0.0 -R github.com/owner/repo --title x --notes y",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let create-draft under release be set to allow or ask or deny or inherit from create`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.release]
                    create = "deny"
                    create-draft = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh release create v1.0.0 -R github.com/owner/repo --draft --title x --notes y",
                expected = DECISION_FOR_EACH_POLICY_UNDER_A_DENIED_PARENT,
            )
        }
    }

    @Test
    fun `should let edit under release be set to allow or ask or deny`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_PUBLISHED_RELEASE)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.release]
                    edit = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let edit-draft under release be set to allow or ask or deny or inherit from edit`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.release]
                    edit = "deny"
                    edit-draft = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x",
                expected = DECISION_FOR_EACH_POLICY_UNDER_A_DENIED_PARENT,
            )
        }
    }

    @Test
    fun `should let re-run under actions be set to allow or ask or deny`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [github.repository.actions]
                    re-run = "$policy"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh run rerun 123 -R github.com/owner/repo",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }

    @Test
    fun `should let access under repository be set to own or writable or any`() {
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_CANNOT_WRITE_TO_THE_REPOSITORY_OF_ANOTHER_USER)

            assertDecisions(
                sandbox = sandbox,
                configuration = { access ->
                    """
                    [github.repository]
                    access = "$access"

                    [github.repository.pull-request]
                    create-draft = "allow"
                    """
                },
                workingDirectory = sandbox.root,
                command = "gh pr create -R github.com/another-user/repo --draft --title x --body y",
                expected = DECISION_FOR_EACH_ACCESS,
            )
        }
    }

    @Test
    fun `should let write-configuration under hook be set to allow or ask or deny`() {
        Sandbox().use { sandbox ->
            assertDecisions(
                sandbox = sandbox,
                configuration = { policy ->
                    """
                    [hook]
                    write-configuration = "$policy"
                    """
                },
                input =
                    """{"cwd":"${sandbox.root}","tool_name":"Edit","tool_input":""" +
                        """{"file_path":"${sandbox.root}/home/.config/claude-gh-admission-hook/config.toml",""" +
                        """"old_string":"allow","new_string":"ask"}}""",
                expected = DECISION_FOR_EACH_POLICY,
            )
        }
    }
}

private fun assertDecisions(
    sandbox: Sandbox,
    configuration: (value: String) -> String,
    workingDirectory: String,
    command: String,
    expected: List<ExpectedDecision>,
) {
    assertDecisions(
        sandbox = sandbox,
        configuration = configuration,
        input = """{"cwd":"$workingDirectory","tool_name":"Bash","tool_input":{"command":"$command"}}""",
        expected = expected,
    )
}

private fun assertDecisions(
    sandbox: Sandbox,
    configuration: (value: String) -> String,
    input: String,
    expected: List<ExpectedDecision>,
) {
    for (expectation in expected) {
        sandbox.configure(configuration = configuration(expectation.whenSetTo).trimIndent())

        val output = respond(input = input.encodeToByteArray())

        assertEquals(
            expected = expectation.decision,
            actual = permissionDecisionIn(output = output),
            message = "The option was set to \"${expectation.whenSetTo}\".",
        )
    }
}

private class ExpectedDecision(
    val whenSetTo: String,
    val decision: String?,
)

private val DECISION_FOR_EACH_POLICY =
    listOf(
        ExpectedDecision(whenSetTo = "allow", decision = null),
        ExpectedDecision(whenSetTo = "ask", decision = "ask"),
        ExpectedDecision(whenSetTo = "deny", decision = "deny"),
    )

private val DECISION_FOR_EACH_POLICY_UNDER_A_DENIED_PARENT =
    DECISION_FOR_EACH_POLICY + ExpectedDecision(whenSetTo = "inherit", decision = "deny")

private val DECISION_FOR_EACH_ACCESS =
    listOf(
        ExpectedDecision(whenSetTo = "own", decision = "deny"),
        ExpectedDecision(whenSetTo = "writable", decision = "deny"),
        ExpectedDecision(whenSetTo = "any", decision = null),
    )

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
