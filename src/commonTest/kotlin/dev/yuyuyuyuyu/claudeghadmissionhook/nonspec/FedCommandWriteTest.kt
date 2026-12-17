package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class FedCommandWriteTest {
    @Test
    fun `should deny a group of subcommands that xargs could complete into a write`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"echo merge 5 | xargs gh pr"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This gh command is run through xargs or parallel, which adds arguments that this hook cannot " +
                        "see, and they could turn it into a write. Give gh all of its arguments on the command line " +
                        "itself.",
            )
        }
    }

    @Test
    fun `should deny a request that xargs could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"echo -X DELETE | xargs gh api """ +
                            """repos/o/r/git/refs/heads/x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This gh command is run through xargs or parallel, which adds arguments that this hook cannot " +
                        "see, and they could turn it into a write. Give gh all of its arguments on the command line " +
                        "itself.",
            )
        }
    }

    @Test
    fun `should deny a group of subcommands that parallel could complete into a write`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"echo merge 5 | parallel gh pr"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This gh command is run through xargs or parallel, which adds arguments that this hook cannot " +
                        "see, and they could turn it into a write. Give gh all of its arguments on the command line " +
                        "itself.",
            )
        }
    }

    @Test
    fun `should deny when xargs could name the gh subcommand`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"echo pr merge 5 | xargs gh"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This gh command is run through xargs or parallel, which adds arguments that this hook cannot " +
                        "see, and they could turn it into a write. Give gh all of its arguments on the command line " +
                        "itself.",
            )
        }
    }

    @Test
    fun `should deny a push that xargs could add tags to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"echo --tags | xargs git push origin"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This git command is run through xargs or parallel, which adds arguments that this hook cannot " +
                        "see, and they could turn it into a write. Give git all of its arguments on the command line " +
                        "itself.",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API that xargs could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"echo -X DELETE | xargs curl -q """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This curl command is run through xargs or parallel, which adds arguments that this hook cannot " +
                        "see, and they could turn it into a write. Give curl all of its arguments on the command " +
                        "line itself.",
            )
        }
    }
}
