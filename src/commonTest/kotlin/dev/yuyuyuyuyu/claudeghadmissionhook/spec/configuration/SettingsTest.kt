package dev.yuyuyuyuyu.claudeghadmissionhook.spec.configuration

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.DECISION_FOR_EACH_LIST
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.REPOSITORY_ON_A_NON_DEFAULT_BRANCH
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.permissionDecisionIn
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTest {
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

private const val GITHUB_WITH_A_DRAFT_RELEASE = """#!/bin/sh
case "${'$'}1" in
  release) echo true ;;
  api) echo "HTTP/2.0 404 Not Found" ;;
esac
"""
