package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DenialTest {
    @Test
    fun `should tell Claude Code which writes are enabled when a write is denied`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    push-non-default = "allow"

                    [github.repository.pull-request]
                    create-draft = "ask"

                    [github.repository.release]
                    create-draft = "deny"
                    """.trimIndent(),
            )
            val input = """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":{"command":"gh pr merge 5"}}"""

            // Act
            val output = respond(input = input.encodeToByteArray())

            // Assert
            assertEquals(expected = "deny", actual = permissionDecisionIn(output = output))
            val reason = permissionDecisionReasonIn(output = output).orEmpty()
            val enabledWrites =
                reason
                    .substringAfter(
                        delimiter = "the only exceptions are the ones the user has enabled: ",
                        missingDelimiterValue = "",
                    ).substringBefore(delimiter = ". ")
            assertContains(
                charSequence = enabledWrites,
                other = "pushing a non-default branch, as in `git push -u origin refs/heads/NON-DEFAULT-BRANCH`",
            )
            assertContains(
                charSequence = enabledWrites,
                other =
                    "creating a draft pull request, as in `gh pr create -R HOST/OWNER/REPO --draft --title TITLE`",
            )
            assertFalse(actual = "creating a draft release" in reason)
        }
    }
}
