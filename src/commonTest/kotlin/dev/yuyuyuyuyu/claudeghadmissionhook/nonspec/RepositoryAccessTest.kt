package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.GitHubAnswer
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val DRAFT_PULL_REQUESTS_IN_WRITABLE_REPOSITORIES = """
[github.repository]
access = "writable"

[github.repository.pull-request]
create-draft = "allow"
"""
private const val DRAFT_PULL_REQUESTS_ANYWHERE = """
[github.repository]
access = "any"

[github.repository.pull-request]
create-draft = "allow"
"""
private const val PUSHES_OF_NON_DEFAULT_BRANCHES = """
[github.repository.branch]
push-non-default = "allow"
"""
private const val PERMISSION_QUERY =
    "api --hostname github.com graphql * owner=another-user -f name=repo --jq .data.repository.viewerPermission"

class RepositoryAccessTest {
    @Test
    fun `should let a write through in a repository the user can write to when writable repositories are allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = DRAFT_PULL_REQUESTS_IN_WRITABLE_REPOSITORIES)
            sandbox.gitHub(answers = listOf(GitHubAnswer(arguments = PERMISSION_QUERY, output = "WRITE\n")))

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr create -R github.com/another-user/repo --draft --title x"),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write in a repository the user can only read when writable repositories are allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = DRAFT_PULL_REQUESTS_IN_WRITABLE_REPOSITORIES)
            sandbox.gitHub(answers = listOf(GitHubAnswer(arguments = PERMISSION_QUERY, output = "READ\n")))

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr create -R github.com/another-user/repo --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`gh pr create` is only let through in a repository the user can write to.",
            )
        }
    }

    @Test
    fun `should let a write through without looking up the repository when any repository is allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = DRAFT_PULL_REQUESTS_ANYWHERE)
            sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "gh pr create --draft --title x"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should deny pushing to a repository on GitHub that another user owns`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = PUSHES_OF_NON_DEFAULT_BRANCHES)
            sandbox.git("config", "remote.origin.pushurl", "git@github.com:another-user/repo.git")
            sandbox.gitHub(answers = GITHUB_WHERE_ANOTHER_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push -u origin refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`git push` is only let through in a repository the user owns.",
            )
        }
    }

    @Test
    fun `should let a push through to a repository on GitHub that the user owns`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = PUSHES_OF_NON_DEFAULT_BRANCHES)
            sandbox.git("config", "remote.origin.pushurl", "https://github.com/owner/repo.git")
            sandbox.gitHub(answers = GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY)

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
    fun `should deny pushing to a remote whose address this hook cannot read as a repository on GitHub`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = PUSHES_OF_NON_DEFAULT_BRANCHES)
            sandbox.git("config", "remote.origin.pushurl", "https://example.com/repo.git")
            sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push -u origin refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "which this hook cannot read as a repository on a GitHub host",
            )
        }
    }

    @Test
    fun `should say in a denial which repositories the enabled writes are limited to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = PUSHES_OF_NON_DEFAULT_BRANCHES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "gh pr merge 5"))

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other = "Each of them is let through only in a repository the user owns.",
            )
        }
    }
}
