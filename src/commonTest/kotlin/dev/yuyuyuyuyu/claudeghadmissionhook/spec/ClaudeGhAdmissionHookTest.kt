package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClaudeGhAdmissionHookTest {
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
    fun `should read the configuration from XDG_CONFIG_HOME when it is set`() {
        // Arrange
        sandbox.environment(name = "XDG_CONFIG_HOME", value = "${sandbox.root}/xdg")
        sandbox.write(
            path = "${sandbox.root}/xdg/claude-gh-admission-hook/config.json",
            text = """{"allow": ["pushToNonDefaultBranch"]}""",
        )
        sandbox.configure(configuration = """{"ask": ["pushToNonDefaultBranch"]}""")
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
    fun `should fall back to the config folder in HOME when XDG_CONFIG_HOME is not set`() {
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

private val DECISION_FOR_EACH_LIST = mapOf("allow" to null, "ask" to "ask", "deny" to "deny")

private const val REPOSITORY_ON_A_NON_DEFAULT_BRANCH = """
git init --quiet --initial-branch=main work
git -C work -c user.name=x -c user.email=x@example.com commit --quiet --allow-empty -m x
git clone --quiet --bare work remote.git
cd work
git remote add origin ../remote.git
git switch --quiet -c feature/x
echo a > a
git add a
git -c user.name=x -c user.email=x@example.com commit --quiet -m a
"""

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
