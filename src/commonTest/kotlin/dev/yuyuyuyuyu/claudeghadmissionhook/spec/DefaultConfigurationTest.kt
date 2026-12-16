package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultConfigurationTest {
    private val sandbox = Sandbox()

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should deny a write to GitHub when the user has enabled none`() {
        // Arrange
        val work = sandbox.arrange(script = REPOSITORY_ON_A_NON_DEFAULT_BRANCH)
        val input =
            """{"cwd":"$work","tool_name":"Bash","tool_input":""" +
                """{"command":"git push -u origin refs/heads/feature/x"}}"""

        // Act
        val output = respond(input = input.encodeToByteArray())

        // Assert
        assertEquals(expected = "deny", actual = permissionDecisionIn(output = output))
    }

    @Test
    fun `should ask before the configuration of this hook is edited when writeConfiguration is in no list`() {
        // Arrange
        sandbox.configure(configuration = """{"allow": ["pushToNonDefaultBranch"]}""")
        val input =
            """{"cwd":"${sandbox.root}","tool_name":"Edit","tool_input":""" +
                """{"file_path":"${sandbox.root}/home/.config/claude-gh-admission-hook/config.json",""" +
                """"old_string":"allow","new_string":"ask"}}"""

        // Act
        val output = respond(input = input.encodeToByteArray())

        // Assert
        assertEquals(expected = "ask", actual = permissionDecisionIn(output = output))
    }
}
