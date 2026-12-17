package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EmptyCommitPushTest {
    private val sandbox = Sandbox().also { it.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES) }

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should deny a push whose newest commit is empty`() {
        // Arrange
        sandbox.createRepositoryOnANonDefaultBranch()
        sandbox.commit(message = "empty", allowEmpty = true)

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other = "`git push` would send an empty commit, one that changes no file:",
        )
    }

    @Test
    fun `should deny a push with an empty commit under a commit that changes a file`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")
        sandbox.commit(message = "empty", allowEmpty = true)
        sandbox.write(path = "${sandbox.repositoryPath}/a", text = "a\n")
        sandbox.git("add", "a")
        sandbox.commit(message = "a")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push that names nothing when it would send an empty commit`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")
        sandbox.git("config", "branch.feature/x.remote", "origin")
        sandbox.git("config", "branch.feature/x.merge", "refs/heads/feature/x")
        sandbox.commit(message = "empty", allowEmpty = true)

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push that sends an empty commit from a subdirectory of the work tree`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")
        sandbox.write(path = "${sandbox.repositoryPath}/d/a", text = "a\n")
        sandbox.git("add", "d")
        sandbox.commit(message = "a")
        sandbox.commit(message = "empty", allowEmpty = true)
        sandbox.write(path = "${sandbox.repositoryPath}/b", text = "b\n")
        sandbox.git("add", "b")
        sandbox.commit(message = "b")
        val directory = "${sandbox.repositoryPath}/d"

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD"}}""",
                directory = directory,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push in a command that also makes a commit`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git commit --allow-empty -m x && git """ +
                        """push origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` is let through only after this hook has looked at the commits it would send, and " +
                    "this command also may add commits to a branch with `git commit`, so those commits are not there " +
                    "yet when this hook looks. Run `git push` in a call of its own.",
        )
    }

    @Test
    fun `should deny a push in a command that also moves a branch with git reset`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git reset --hard HEAD && git push """ +
                        """origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a push when the commit to send cannot be found`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push origin """ +
                        """refs/heads/feature/y:refs/heads/feature/y"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` is let through only after this hook has made sure that it sends no empty commit, and " +
                    "that could not be done",
        )
    }

    @Test
    fun `should let a push through when every commit it sends changes a file`() {
        // Arrange
        sandbox.createRepositoryOnANonDefaultBranch()

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should let a push through when its empty commit is already on the remote`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.commit(message = "empty", allowEmpty = true)
        sandbox.git("push", "--quiet", "origin", "main")
        sandbox.git("switch", "--quiet", "-c", "feature/x")
        sandbox.write(path = "${sandbox.repositoryPath}/a", text = "a\n")
        sandbox.git("add", "a")
        sandbox.commit(message = "a")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should let a push through when it sends a merge commit`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/y")
        sandbox.write(path = "${sandbox.repositoryPath}/b", text = "b\n")
        sandbox.git("add", "b")
        sandbox.commit(message = "b")
        sandbox.git("switch", "--quiet", "-c", "feature/x", "main")
        sandbox.write(path = "${sandbox.repositoryPath}/a", text = "a\n")
        sandbox.git("add", "a")
        sandbox.commit(message = "a")
        sandbox.git("merge", "--quiet", "--no-edit", "feature/y")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push -u origin """ +
                        """refs/heads/feature/x"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertNull(actual = outcome.decision)
    }
}
