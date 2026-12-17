package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ForcedPushTest {
    private val sandbox = Sandbox().also { it.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES) }

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should ask when the force flag is given in full`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push --force origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the force flag is given in its short form`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push -f origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the force flag is grouped with other short flags`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push -uf origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the force flag is abbreviated`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push --forc origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the push is forced with a lease`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push --force-with-lease origin """ +
                        """HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when the lease names what it expects`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    """{"tool_name":"Bash","tool_input":{"command":"git push """ +
                        """--force-with-lease=feature/x:abc123 origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when a refspec is forced with a plus sign`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin +HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask when a push that names nothing is forced by the git configuration`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")
        sandbox.git("config", "remote.origin.push", "+refs/heads/feature/x:refs/heads/feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should say why a forced push is put to the user`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push --force origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertContains(
            charSequence = outcome.reason,
            other =
                "`git push` would be forced, so it can replace commits that are already on the remote branch, as " +
                    "a push after `git commit --amend` does.",
        )
    }

    @Test
    fun `should deny a forced push that also sends tags`() {
        // Arrange

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push --force --tags"}}""",
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should let a push through when a push option glued to its flag contains an f`() {
        // Arrange
        sandbox.createRepositoryWithAnOrigin()
        sandbox.git("switch", "--quiet", "-c", "feature/x")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = """{"tool_name":"Bash","tool_input":{"command":"git push -ofast origin HEAD"}}""",
                directory = sandbox.repositoryPath,
            )

        // Assert
        assertNull(actual = outcome.decision)
    }
}
