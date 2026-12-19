package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class PullRequestEditTest {
    @Test
    fun `should ask when the edit changes the title`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--title x"}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when the body comes from a quoted command substitution`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--body \"${'$'}(cat body.md)\""}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when the edit is hidden in a nested shell`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"bash -c \"gh pr edit 5 -R """ +
                            """github.com/owner/repo --body z\""}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when the repository is named before the subcommand`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh -R github.com/owner/repo pr edit 5 """ +
                            """--body z"}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when a redirection follows the command`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--title x 2>&1"}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny editing a draft pull request in a repository owned by another user`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST_IN_ANOTHER_USERS_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 """ +
                            """-R github.com/another-user/repo --body z"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "github.com/another-user/repo is owned by another-user, not by owner, whom gh is signed in as on " +
                        "github.com. `gh pr edit` is only let through in a repository the user owns.",
            )
        }
    }

    @Test
    fun `should deny editing a pull request that is ready for review`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--body z"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny editing a draft pull request that is closed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_CLOSED_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--body z"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "Pull request 5 in github.com/owner/repo is closed",
            )
        }
    }

    @Test
    fun `should deny rather than wait when GitHub does not answer`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--body z"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when the pull request is not named by its number`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit -R github.com/owner/repo """ +
                            """--body z"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when the repository is not named`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 --body z"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when the repository is named without its host`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R owner/repo --body z"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should say how to name in full a repository named without its host`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R owner/repo --body x"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other = "If the repository is on github.com, that is -R github.com/owner/repo.",
            )
        }
    }

    @Test
    fun `should deny when a flag ahead of the subcommand would make gh run another one`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr --subject edit merge 5 -R """ +
                            """github.com/owner/repo"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when a comment follows the command`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--title x # --body y"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when an unquoted expansion could turn into further flags`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--title x ${'$'}EXTRA"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a flag GitHub has not shipped yet`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr edit 5 -R github.com/owner/repo """ +
                            """--some-future-flag x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny editing a pull request it cannot find`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)
            val payload =
                bashPayload(command = "gh pr edit 999999999 -R github.com/owner/repo --body z")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "whether 999999999 in github.com/owner/repo is one could not be found out: `gh pr view` failed " +
                        "(GraphQL: Could not resolve to a PullRequest.)",
            )
        }
    }

    @Test
    fun `should ask about the edit a denial gives when the pull request is named by its URL`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)
            val denial =
                sandbox.respondTo(
                    payload =
                        bashPayload(command = "gh pr edit https://github.com/owner/repo/pull/5 --body x"),
                )
            val command = commandIn(reason = denial.reason, introduction = "Here that is")

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "$command --body x"))

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask about the edit a denial gives when the number of the pull request follows a hash`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_PULL_REQUEST)
            val denial =
                sandbox.respondTo(
                    payload =
                        bashPayload(command = """gh pr edit "#5" -R github.com/owner/repo --body x"""),
                )
            val command = commandIn(reason = denial.reason, introduction = "Here that is")

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "$command --body x"))

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }
}
