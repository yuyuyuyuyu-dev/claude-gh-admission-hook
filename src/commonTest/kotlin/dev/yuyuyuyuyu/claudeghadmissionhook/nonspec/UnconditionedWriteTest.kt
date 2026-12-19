package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UnconditionedWriteTest {
    @Test
    fun `should let the default branch be pushed when every branch may be pushed`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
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
                    payload = bashPayload(command = "git push -u origin HEAD"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before force-pushing the default branch when that is set to ask`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    force-push = "ask"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --force-with-lease -u origin refs/heads/main"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`git push` would push to main, which is the default branch of origin, and it would be forced.",
            )
        }
    }

    @Test
    fun `should let a pull request that is ready for review be created when pull requests are allowed`() {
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
                sandbox.respondTo(payload = bashPayload(command = "gh pr create -R github.com/owner/repo --title x"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a pull request that is ready for review be edited when editing pull requests is allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.pull-request]
                    edit = "allow"
                    """.trimIndent(),
            )
            sandbox.gitHub(answers = GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW)

            // Act
            val outcome =
                sandbox.respondTo(payload = bashPayload(command = "gh pr edit 5 -R github.com/owner/repo --body z"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a release be published when releases are allowed and tag pushes are denied`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.release]
                    create = "allow"

                    [github.repository.tag]
                    push = "deny"
                    """.trimIndent(),
            )
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 -R github.com/owner/repo --title x"),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a published release be edited when editing releases is allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.release]
                    edit = "allow"
                    """.trimIndent(),
            )
            sandbox.gitHub(answers = GITHUB_WITH_A_PUBLISHED_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x"),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let the default branch be pushed when only other branches are denied`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    push = "allow"
                    push-non-default = "deny"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin refs/heads/main"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when a branch that needs asking is pushed along with the default branch`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            sandbox.git("branch", "feature/x")
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    push = "allow"
                    push-non-default = "ask"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin refs/heads/main refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny pushing a branch that is denied along with the default branch`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            sandbox.git("branch", "feature/x")
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    push = "allow"
                    push-non-default = "deny"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin refs/heads/main refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should let a pull request that is ready for review be edited when only drafts are denied`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.pull-request]
                    edit = "allow"
                    edit-draft = "deny"
                    """.trimIndent(),
            )
            sandbox.gitHub(answers = GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW)

            // Act
            val outcome =
                sandbox.respondTo(payload = bashPayload(command = "gh pr edit 5 -R github.com/owner/repo --body z"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }
}
