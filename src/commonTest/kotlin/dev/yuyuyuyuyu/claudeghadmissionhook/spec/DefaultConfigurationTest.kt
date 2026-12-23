package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DefaultConfigurationTest {
    @Test
    fun `should let GitHub be read when the user has enabled no write`() {
        // Arrange
        Sandbox().use { sandbox ->
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                    """{"command":"gh pr view 1 -R github.com/owner/repo"}}"""

            // Act
            val output = respond(input = input.encodeToByteArray())

            // Assert
            assertNull(actual = output)
        }
    }

    @Test
    fun `should deny a write to GitHub when the user has enabled none`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push -u origin refs/heads/feature/x"}}"""

            // Act
            val output = respond(input = input.encodeToByteArray())

            // Assert
            assertEquals(expected = "deny", actual = permissionDecisionIn(output = output))
        }
    }

    @Test
    fun `should ask before the configuration of this hook is edited when write-configuration under hook is not set`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    push-non-default = "allow"
                    """.trimIndent(),
            )
            val input =
                """{"cwd":"${sandbox.root}","tool_name":"Edit","tool_input":""" +
                    """{"file_path":"${sandbox.root}/home/.config/claude-gh-admission-hook/config.toml",""" +
                    """"old_string":"allow","new_string":"ask"}}"""

            // Act
            val output = respond(input = input.encodeToByteArray())

            // Assert
            assertEquals(expected = "ask", actual = permissionDecisionIn(output = output))
        }
    }
}
