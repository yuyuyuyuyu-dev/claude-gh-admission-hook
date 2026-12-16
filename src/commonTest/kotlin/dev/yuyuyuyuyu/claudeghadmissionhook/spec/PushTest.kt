package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PushTest {
    private val sandbox = Sandbox()

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should let pushToNonDefaultBranch be set to allow or ask or deny`() {
        // Arrange
        val work = sandbox.arrange(script = REPOSITORY_ON_A_NON_DEFAULT_BRANCH)
        val input =
            """{"cwd":"$work","tool_name":"Bash","tool_input":""" +
                """{"command":"git push -u origin refs/heads/feature/x"}}"""

        // Act
        val decisions =
            DECISION_FOR_EACH_LIST.keys.associateWith { list ->
                sandbox.configure(configuration = """{"$list": ["pushToNonDefaultBranch"]}""")
                permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
            }

        // Assert
        assertEquals(expected = DECISION_FOR_EACH_LIST, actual = decisions)
    }

    @Test
    fun `should let forcePushToNonDefaultBranch be set to allow or ask or deny`() {
        // Arrange
        val work = sandbox.arrange(script = REPOSITORY_ON_A_NON_DEFAULT_BRANCH)
        val input =
            """{"cwd":"$work","tool_name":"Bash","tool_input":""" +
                """{"command":"git push --force-with-lease -u origin refs/heads/feature/x"}}"""

        // Act
        val decisions =
            DECISION_FOR_EACH_LIST.keys.associateWith { list ->
                sandbox.configure(configuration = """{"$list": ["forcePushToNonDefaultBranch"]}""")
                permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
            }

        // Assert
        assertEquals(expected = DECISION_FOR_EACH_LIST, actual = decisions)
    }
}
