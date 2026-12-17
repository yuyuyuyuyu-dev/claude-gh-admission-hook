package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class GhWriteTest {
    @Test
    fun `should deny merging a pull request`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr merge 5"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny reviewing a pull request`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr review 5 --approve"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny commenting on an issue`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh issue comment 12 --body hi"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny changing repository settings`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh repo edit --visibility public"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny deleting a repository`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh repo delete owner/name"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny setting a secret`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh secret set TOKEN"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a subcommand GitHub has not shipped yet`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr some-future-write 5"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny reading the credential gh stored`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh auth token"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write that a flag ahead of the subcommand makes look like a read`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh pr --subject view merge 5"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny when an expansion ahead of the subcommand could name another one`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh -R ${'$'}REPO pr view 5"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """${'$'}REPO comes before the end of the gh subcommand and contains a shell expansion or """ +
                        "pattern, so which subcommand gh would run cannot be determined. Write the subcommand out " +
                        "literally, and put the flags after it.",
            )
        }
    }

    @Test
    fun `should deny changing the visibility of a codespace port`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh codespace ports visibility """ +
                            """80:public"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh codespace ports visibility` is not on this hook's allow-list of gh subcommands that only " +
                        "read from GitHub, so it cannot be shown to leave GitHub unchanged. Read the data with a gh " +
                        "command that is on the list, or ask the user to run this one. If `gh codespace ports " +
                        "visibility` really only reads, the allow-list in claude-gh-admission-hook is what needs the " +
                        "entry.",
            )
        }
    }

    @Test
    fun `should deny forwarding a codespace port`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh codespace ports forward 80:80"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh codespace ports forward` is not on this hook's allow-list of gh subcommands that only read " +
                        "from GitHub, so it cannot be shown to leave GitHub unchanged. Read the data with a gh " +
                        "command that is on the list, or ask the user to run this one. If `gh codespace ports " +
                        "forward` really only reads, the allow-list in claude-gh-admission-hook is what needs the " +
                        "entry.",
            )
        }
    }

    @Test
    fun `should deny a write that follows the creation of a draft pull request`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh pr create -R github.com/owner/repo """ +
                            """--draft --title x && gh pr merge 5"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny showing the credential gh stored along with the login state`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh auth status --show-token"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh auth status` was given --show-token, which could print the credential gh stored, and with " +
                        "that credential any write can be made past this hook. Run `gh auth status` without it.",
            )
        }
    }
}
