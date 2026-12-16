package dev.yuyuyuyuyu.claudeghadmissionhook.spec.configuration

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.REPOSITORY_ON_A_NON_DEFAULT_BRANCH
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNull

class ConfigurationLocationTest {
    private val sandbox = Sandbox()

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should read the configuration from the config folder in HOME by default`() {
        // Arrange
        sandbox.environment(name = "XDG_CONFIG_HOME", value = null)
        sandbox.write(
            path = "${sandbox.root}/home/.config/claude-gh-admission-hook/config.json",
            text = """{"allow": ["pushToNonDefaultBranch"]}""",
        )
        val work = sandbox.arrange(script = REPOSITORY_ON_A_NON_DEFAULT_BRANCH)
        val input =
            """{"cwd":"$work","tool_name":"Bash","tool_input":""" +
                """{"command":"git push -u origin refs/heads/feature/x"}}"""

        // Act
        val output = respond(input = input.encodeToByteArray())

        // Assert
        assertNull(actual = output)
    }

    @Test
    fun `should read the configuration from XDG_CONFIG_HOME when it is set`() {
        // Arrange
        sandbox.environment(name = "XDG_CONFIG_HOME", value = "${sandbox.root}/xdg")
        sandbox.write(
            path = "${sandbox.root}/xdg/claude-gh-admission-hook/config.json",
            text = """{"allow": ["pushToNonDefaultBranch"]}""",
        )
        val work = sandbox.arrange(script = REPOSITORY_ON_A_NON_DEFAULT_BRANCH)
        val input =
            """{"cwd":"$work","tool_name":"Bash","tool_input":""" +
                """{"command":"git push -u origin refs/heads/feature/x"}}"""

        // Act
        val output = respond(input = input.encodeToByteArray())

        // Assert
        assertNull(actual = output)
    }
}
