package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InheritedPolicyTest {
    @Test
    fun `should let a draft pull request through when only pull requests in general are allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.pull-request]
                    create = "allow"
                    """.trimIndent(),
            )
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr create -R github.com/owner/repo --draft --title x"),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should follow the general setting when the draft setting is set to inherit`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.pull-request]
                    create = "ask"
                    create-draft = "inherit"
                    """.trimIndent(),
            )
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr create -R github.com/owner/repo --draft --title x"),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should let a draft pull request through while asking before one that is ready for review`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.pull-request]
                    create = "ask"
                    create-draft = "allow"
                    """.trimIndent(),
            )
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            // Act
            val draft =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr create -R github.com/owner/repo --draft --title x"),
                )
            val ready =
                sandbox.respondTo(payload = bashPayload(command = "gh pr create -R github.com/owner/repo --title x"))

            // Assert
            assertNull(actual = draft.decision)
            assertEquals(expected = "ask", actual = ready.decision)
        }
    }

    @Test
    fun `should let a non-default branch be pushed when every branch may be pushed`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    push = "allow"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push -u origin refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should deny every write when a setting without a general one is set to inherit`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.pull-request]
                    create = "inherit"
                    """.trimIndent(),
            )

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "gh pr create --draft --title x"))

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = """because github.repository.pull-request.create is not one of "allow", "ask", "deny"""",
            )
        }
    }

    @Test
    fun `should offer inherit as a value of a setting that has a general one`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.pull-request]
                    create-draft = "follow"
                    """.trimIndent(),
            )

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "gh pr create --draft --title x"))

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    """because github.repository.pull-request.create-draft is not one of "allow", "ask", "deny", """ +
                        """"inherit"""",
            )
        }
    }
}
