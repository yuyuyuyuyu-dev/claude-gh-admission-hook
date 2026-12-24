package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertNull

class ConfigurationLocationTest {
    @Test
    fun `should read the configuration from the config folder in HOME by default`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.environment(name = "XDG_CONFIG_HOME", value = null)
            sandbox.write(
                path = "${sandbox.root}/home/.config/claude-gh-admission-hook/config.toml",
                text =
                    """
                    [github.repository.branch]
                    push-non-default = "allow"
                    """.trimIndent(),
            )
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push -u origin refs/heads/feature/x"}}"""

            // Act
            val output = respond(input = input.encodeToByteArray())

            // Assert
            assertNull(actual = output)
        }
    }

    @Test
    fun `should read the configuration from XDG_CONFIG_HOME when it is set`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.environment(name = "XDG_CONFIG_HOME", value = "${sandbox.root}/xdg")
            sandbox.write(
                path = "${sandbox.root}/xdg/claude-gh-admission-hook/config.toml",
                text =
                    """
                    [github.repository.branch]
                    push-non-default = "allow"
                    """.trimIndent(),
            )
            val input =
                """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                    """{"command":"git push -u origin refs/heads/feature/x"}}"""

            // Act
            val output = respond(input = input.encodeToByteArray())

            // Assert
            assertNull(actual = output)
        }
    }
}
