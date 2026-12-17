package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ToolWriteTest {
    @Test
    fun `should deny turning auto-merge on with the tool of the desktop app`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"mcp__ccd_pr__set_auto_merge","tool_input":{"url":"https://github.com/o""" +
                            """/r/pull/5","enabled":true,"merge_method":"squash"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`mcp__ccd_pr__set_auto_merge` is not on this hook's allow-list of the pull request tools of the " +
                        "Claude desktop app that leave GitHub unchanged, so it cannot be shown to leave GitHub " +
                        "unchanged. If `mcp__ccd_pr__set_auto_merge` really leaves GitHub unchanged, the allow-list " +
                        "in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny turning auto-merge off with the tool of the desktop app`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"mcp__ccd_pr__set_auto_merge","tool_input":{"url":"https://github.com/o""" +
                            """/r/pull/5","enabled":false}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a pull request tool of the desktop app that the app has not shipped yet`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"mcp__ccd_pr__some_future_write","tool_input":{"url":"https://github.co""" +
                            """m/o/r/pull/5"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write that a tool other than Bash runs`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Monitor","tool_input":{"command":"gh pr merge """ +
                            """5","description":"x","timeout_ms":1000}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }
}
