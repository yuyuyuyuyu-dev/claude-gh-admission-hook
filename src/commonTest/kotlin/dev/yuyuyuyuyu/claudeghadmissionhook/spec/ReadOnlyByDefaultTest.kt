package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadOnlyByDefaultTest {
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
}
