package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReleaseTest {
    private val sandbox = Sandbox()

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should let createDraftRelease be set to allow or ask or deny`() {
        // Arrange
        val input =
            """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                """{"command":"gh release create v1.0.0 --draft --title x --notes y"}}"""

        // Act
        val decisions =
            DECISION_FOR_EACH_LIST.keys.associateWith { list ->
                sandbox.configure(configuration = """{"$list": ["createDraftRelease"]}""")
                permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
            }

        // Assert
        assertEquals(expected = DECISION_FOR_EACH_LIST, actual = decisions)
    }

    @Test
    fun `should let editDraftRelease be set to allow or ask or deny`() {
        // Arrange
        sandbox.gitHub(standIn = GITHUB_WITH_A_DRAFT_RELEASE)
        val input =
            """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                """{"command":"gh release edit v1.0.0 -R github.com/owner/repo --notes x"}}"""

        // Act
        val decisions =
            DECISION_FOR_EACH_LIST.keys.associateWith { list ->
                sandbox.configure(configuration = """{"$list": ["editDraftRelease"]}""")
                permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
            }

        // Assert
        assertEquals(expected = DECISION_FOR_EACH_LIST, actual = decisions)
    }
}

private const val GITHUB_WITH_A_DRAFT_RELEASE = """#!/bin/sh
case "${'$'}1" in
  release) echo true ;;
  api) echo "HTTP/2.0 404 Not Found" ;;
esac
"""
