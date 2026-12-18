package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigurationOptionsTest {
    @Test
    fun `should let push-non-default under branch be set to allow or ask or deny`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push -u origin refs/heads/feature/x"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.branch]
                            push-non-default = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let force-push-non-default under branch be set to allow or ask or deny`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push --force-with-lease -u origin refs/heads/feature/x"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.branch]
                            force-push-non-default = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let push under tag be set to allow or ask or deny`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.git("tag", "v1.0.0")
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push origin refs/tags/v1.0.0"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.tag]
                            push = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let create-draft under pull-request be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr create -R github.com/owner/repo --draft --title x --body y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.pull-request]
                            create-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let edit-draft under pull-request be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr edit 5 -R github.com/owner/repo --body z"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.pull-request]
                            edit-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let create-draft under release be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh release create v1.0.0 -R github.com/owner/repo --draft --title x --notes y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.release]
                            create-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let edit-draft under release be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh release edit v1.0.0 -R github.com/owner/repo --notes x"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.release]
                            edit-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let write-configuration under hook be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Edit","tool_input":""" +
                    """{"file_path":"${sandbox.root}/home/.config/claude-gh-admission-hook/config.toml",""" +
                    """"old_string":"allow","new_string":"ask"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [hook]
                            write-configuration = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }
}

private val DECISION_FOR_EACH_RULE = mapOf("allow" to null, "ask" to "ask", "deny" to "deny")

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
