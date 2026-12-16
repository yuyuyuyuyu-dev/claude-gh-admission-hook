package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PullRequestTest {
    private val sandbox = Sandbox()

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should let createDraftPullRequest be set to allow or ask or deny`() {
        // Arrange
        sandbox.gitHub(standIn = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)
        val input =
            """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                """{"command":"gh pr create -R github.com/owner/repo --draft --title x --body y"}}"""

        // Act
        val decisions =
            DECISION_FOR_EACH_LIST.keys.associateWith { list ->
                sandbox.configure(configuration = """{"$list": ["createDraftPullRequest"]}""")
                permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
            }

        // Assert
        assertEquals(expected = DECISION_FOR_EACH_LIST, actual = decisions)
    }

    @Test
    fun `should let editDraftPullRequest be set to allow or ask or deny`() {
        // Arrange
        sandbox.gitHub(standIn = GITHUB_WITH_A_DRAFT_PULL_REQUEST)
        val input =
            """{"cwd":"${sandbox.root}","tool_name":"Bash","tool_input":""" +
                """{"command":"gh pr edit 5 -R github.com/owner/repo --body z"}}"""

        // Act
        val decisions =
            DECISION_FOR_EACH_LIST.keys.associateWith { list ->
                sandbox.configure(configuration = """{"$list": ["editDraftPullRequest"]}""")
                permissionDecisionIn(output = respond(input = input.encodeToByteArray()))
            }

        // Assert
        assertEquals(expected = DECISION_FOR_EACH_LIST, actual = decisions)
    }
}

private const val GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY = """#!/bin/sh
echo "owner owner"
"""

private const val GITHUB_WITH_A_DRAFT_PULL_REQUEST = """#!/bin/sh
case "${'$'}1" in
  pr) echo "OPEN true" ;;
  *) echo "owner owner" ;;
esac
"""
