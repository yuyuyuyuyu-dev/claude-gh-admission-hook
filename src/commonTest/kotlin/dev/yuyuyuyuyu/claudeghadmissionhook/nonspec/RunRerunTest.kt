package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val RE_RUNS = """
[github.repository.actions]
re-run = "allow"
"""

class RunRerunTest {
    @Test
    fun `should let only the failed jobs of a run be re-run`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh run rerun 123 --failed -R github.com/owner/repo"),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a single job be re-run with debug logging`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh run rerun -d -j 456 -R github.com/owner/repo"),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a re-run in a repository that another user owns`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)
            sandbox.gitHub(answers = GITHUB_WHERE_ANOTHER_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh run rerun 123 -R github.com/another-user/repo"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`gh run rerun` is only let through in a repository the user owns.",
            )
        }
    }

    @Test
    fun `should say how to name the repository when a re-run does not name it`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh run rerun 123"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "Name that repository in full: pass -R HOST/OWNER/REPO",
            )
        }
    }

    @Test
    fun `should deny a re-run with a flag this hook does not know`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh run rerun 123 -R github.com/owner/repo --some-future-flag"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "--some-future-flag is not a flag this hook knows for `gh run rerun`",
            )
        }
    }

    @Test
    fun `should deny starting a new run when re-runs are allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh workflow run ci.yml -R github.com/owner/repo"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`gh workflow run` is not on this hook's allow-list",
            )
        }
    }

    @Test
    fun `should deny cancelling a run when re-runs are allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh run cancel 123 -R github.com/owner/repo"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`gh run cancel` is not on this hook's allow-list",
            )
        }
    }

    @Test
    fun `should deny a new run that follows a re-run`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = RE_RUNS)
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        bashPayload(
                            command = "gh run rerun 123 -R github.com/owner/repo && gh workflow run ci.yml",
                        ),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`gh workflow run` is not on this hook's allow-list",
            )
        }
    }
}
