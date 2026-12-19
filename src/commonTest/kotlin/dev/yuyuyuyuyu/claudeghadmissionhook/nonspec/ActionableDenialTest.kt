package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ActionableDenialTest {
    @Test
    fun `should explain the method a body flag implies`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -d x """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other = "Note that a body flag such as -d, -F or -T sets the method even when -X is absent.",
            )
        }
    }

    @Test
    fun `should say what to do instead`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr merge 5"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other = "Ask the user to run it themselves if the write is genuinely needed.",
            )
        }
    }

    @Test
    fun `should say the block is permanent so it is not retried`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr merge 5"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This is a permanent PreToolUse hook, not a transient failure: retrying the command, or " +
                        "rewording or wrapping it to do the same thing, will not change the answer.",
            )
        }
    }

    @Test
    fun `should say that running a command the way a denial says to is not a workaround`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr create --title x"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "Running the command the way this reason says to, where it says so, is not such a rewording but " +
                        "what this hook asks for.",
            )
        }
    }

    @Test
    fun `should say that a pull request can be created as a draft instead`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr create --title x"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "Creating a draft pull request is enabled instead: pass --draft, and leave marking it as ready " +
                        "to the user.",
            )
        }
    }

    @Test
    fun `should say that a release can be created as a draft instead`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh release create v1.0.0"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "Creating a draft release is enabled instead: pass --draft, and leave publishing it to the user.",
            )
        }
    }

    @Test
    fun `should say how to name the pull request to edit`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr edit --body z"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other = "Name the pull request by its number, as in `gh pr edit 123 -R github.com/OWNER/REPO`.",
            )
        }
    }

    @Test
    fun `should say how to name the repository of a pull request to create`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr create --draft --title x"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "Left to itself, gh may pick another repository, such as the one a fork was made from. Name that " +
                        "repository in full: pass -R HOST/OWNER/REPO, for example -R github.com/OWNER/REPO.",
            )
        }
    }

    @Test
    fun `should say how to name the repository of a release to edit`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 --notes x"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other = "Name that repository in full: pass -R HOST/OWNER/REPO, for example -R github.com/OWNER/REPO.",
            )
        }
    }

    @Test
    fun `should explain why an unreadable command was denied`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr merge 5 --body \"unbalanced"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This command mentions gh, a git tag or the GitHub API, but it could not be tokenized -- an " +
                        "unbalanced quote is the usual cause -- so what it would run cannot be determined. It is " +
                        "denied rather than guessed at. Run the GitHub part as a command of its own.",
            )
        }
    }

    @Test
    fun `should return a reason alongside a denial`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            val payload = bashPayload(command = "gh pr merge 5")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertTrue(actual = outcome.reason.isNotEmpty())
        }
    }

    @Test
    fun `should name the command it rejected`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            val payload = bashPayload(command = "git status && gh pr merge 5")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertContains(charSequence = outcome.reason, other = "gh pr merge")
        }
    }

    @Test
    fun `should name the flag that made a git command a write`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            val payload = bashPayload(command = "git push --tags")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertContains(charSequence = outcome.reason, other = "--tags")
        }
    }

    @Test
    fun `should name the HTTP method that would have been sent`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            val payload = bashPayload(command = "gh api -X DELETE /repos/o/r")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertContains(charSequence = outcome.reason, other = "DELETE")
        }
    }

    @Test
    fun `should return a reason alongside an ask as well`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
            val payload = bashPayload(command = "gh release create v1.0.0 -R github.com/owner/repo --draft --title x")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
            assertTrue(actual = outcome.reason.isNotEmpty())
        }
    }

    @Test
    fun `should stay valid JSON when the command contains quotes`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            val payload =
                bashPayload(command = """gh api -X POST /repos/o/r -f body="quoted"""")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }
}
