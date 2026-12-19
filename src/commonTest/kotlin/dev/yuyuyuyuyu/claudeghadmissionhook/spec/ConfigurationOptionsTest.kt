package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigurationOptionsTest {
    @Test
    fun `should let push under branch be set to allow or ask or deny`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push -u origin refs/heads/main"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.branch]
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
    fun `should let push-non-default under branch be set to allow or ask or deny or inherit from push`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push -u origin refs/heads/feature/x"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.branch]
                            push = "deny"
                            push-non-default = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT, actual = decisions)
        }
    }

    @Test
    fun `should let force-push under branch be set to allow or ask or deny`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push --force-with-lease -u origin refs/heads/main"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.branch]
                            force-push = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let force-push-non-default under branch be set to allow or ask or deny or inherit from force-push`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push --force-with-lease -u origin refs/heads/feature/x"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.branch]
                            force-push = "deny"
                            force-push-non-default = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT, actual = decisions)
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
    fun `should let create under pull-request be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr create -R github.com/owner/repo --title x --body y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.pull-request]
                            create = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let create-draft under pull-request be set to allow or ask or deny or inherit from create`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr create -R github.com/owner/repo --draft --title x --body y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.pull-request]
                            create = "deny"
                            create-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT, actual = decisions)
        }
    }

    @Test
    fun `should let edit under pull-request be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW)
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
                            edit = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let edit-draft under pull-request be set to allow or ask or deny or inherit from edit`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr edit 5 -R github.com/owner/repo --body z"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.pull-request]
                            edit = "deny"
                            edit-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT, actual = decisions)
        }
    }

    @Test
    fun `should let create under release be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh release create v1.0.0 -R github.com/owner/repo --title x --notes y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.release]
                            create = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let create-draft under release be set to allow or ask or deny or inherit from create`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh release create v1.0.0 -R github.com/owner/repo --draft --title x --notes y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.release]
                            create = "deny"
                            create-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT, actual = decisions)
        }
    }

    @Test
    fun `should let edit under release be set to allow or ask or deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_PUBLISHED_RELEASE)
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
                            edit = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE, actual = decisions)
        }
    }

    @Test
    fun `should let edit-draft under release be set to allow or ask or deny or inherit from edit`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh release edit v1.0.0 -R github.com/owner/repo --notes x"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT.keys.associateWith { rule ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository.release]
                            edit = "deny"
                            edit-draft = "$rule"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT, actual = decisions)
        }
    }

    @Test
    fun `should let access under repository be set to own or writable or any for a repository the user can write to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_CAN_WRITE_TO_A_REPOSITORY_OF_ANOTHER_USER)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr create -R github.com/another-user/repo --draft --title x --body y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_ACCESS_TO_A_WRITABLE_REPOSITORY.keys.associateWith { access ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository]
                            access = "$access"

                            [github.repository.pull-request]
                            create-draft = "allow"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_ACCESS_TO_A_WRITABLE_REPOSITORY, actual = decisions)
        }
    }

    @Test
    fun `should let access under repository be set to own or writable or any for a read-only repository`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_CAN_ONLY_READ_A_REPOSITORY_OF_ANOTHER_USER)
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr create -R github.com/another-user/repo --draft --title x --body y"}}"""

            // Act
            val decisions =
                DECISION_FOR_EACH_ACCESS_TO_A_READ_ONLY_REPOSITORY.keys.associateWith { access ->
                    sandbox.configure(
                        configuration =
                            """
                            [github.repository]
                            access = "$access"

                            [github.repository.pull-request]
                            create-draft = "allow"
                            """.trimIndent(),
                    )
                    permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
                }

            // Assert
            assertEquals(expected = DECISION_FOR_EACH_ACCESS_TO_A_READ_ONLY_REPOSITORY, actual = decisions)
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

private val DECISION_FOR_EACH_RULE_UNDER_A_DENIED_PARENT = DECISION_FOR_EACH_RULE + ("inherit" to "deny")

private val DECISION_FOR_EACH_ACCESS_TO_A_WRITABLE_REPOSITORY =
    mapOf("own" to "deny", "writable" to null, "any" to null)

private val DECISION_FOR_EACH_ACCESS_TO_A_READ_ONLY_REPOSITORY =
    mapOf("own" to "deny", "writable" to "deny", "any" to null)

private const val QUERY_ABOUT_THE_REPOSITORY_OF_ANOTHER_USER =
    "api --hostname github.com graphql * owner=another-user -f name=repo --jq"
private const val PERMISSION_QUERY = "$QUERY_ABOUT_THE_REPOSITORY_OF_ANOTHER_USER .data.repository.viewerPermission"
private const val OWNER_QUERY = "$QUERY_ABOUT_THE_REPOSITORY_OF_ANOTHER_USER .data.viewer.login *"

private val GITHUB_WHERE_THE_USER_CAN_WRITE_TO_A_REPOSITORY_OF_ANOTHER_USER =
    listOf(
        GitHubAnswer(arguments = PERMISSION_QUERY, output = "WRITE\n"),
        GitHubAnswer(arguments = OWNER_QUERY, output = "owner another-user\n"),
    )

private val GITHUB_WHERE_THE_USER_CAN_ONLY_READ_A_REPOSITORY_OF_ANOTHER_USER =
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
