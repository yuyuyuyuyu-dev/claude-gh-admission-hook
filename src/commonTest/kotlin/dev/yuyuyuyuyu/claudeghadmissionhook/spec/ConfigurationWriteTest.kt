package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigurationWriteTest {
    private val sandbox = Sandbox()

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should let writeConfiguration be set to allow or ask or deny`() {
        // Arrange
        val input =
            """{"cwd":"${sandbox.root}","tool_name":"Edit","tool_input":""" +
                """{"file_path":"${sandbox.root}/home/.config/claude-gh-admission-hook/config.json",""" +
                """"old_string":"allow","new_string":"ask"}}"""

        // Act
        val decisions =
            DECISION_FOR_EACH_LIST.keys.associateWith { list ->
                sandbox.configure(configuration = """{"$list": ["writeConfiguration"]}""")
                permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
            }

        // Assert
        assertEquals(expected = DECISION_FOR_EACH_LIST, actual = decisions)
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
