package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ConfigurationTest {
    @Test
    fun `should let a read through when no configuration file exists`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "gh pr list")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should deny pushing a non-default branch when no configuration file exists`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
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
                other = "This command would push a branch, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny a forced push when only pushing a non-default branch is allowed`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = """{"allow": ["pushToNonDefaultBranch"]}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --force-with-lease -u origin refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would force-push a branch, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny a push that the git configuration forces when only pushing a non-default branch is allowed`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = """{"allow": ["pushToNonDefaultBranch"]}""")
            sandbox.git("config", "remote.origin.push", "+refs/heads/feature/x:refs/heads/feature/x")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would force-push a branch, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny creating a draft pull request without asking GitHub when no configuration file exists`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr create -R github.com/owner/repo --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would create a pull request, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny editing a draft pull request without asking GitHub when no configuration file exists`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr edit 5 -R github.com/owner/repo --body z"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would edit a pull request, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny creating a draft release when no configuration file exists`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "gh release create v1.0.0 --draft --title x")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would create a release, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny editing a draft release without asking GitHub when no configuration file exists`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would edit a release, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny a write that is not enabled even when xargs runs it`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "echo x | xargs gh release create v1.0.0 --draft --title")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would create a release, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should let a draft pull request be created without asking when createDraftPullRequest is allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"allow": ["createDraftPullRequest"]}""")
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
    fun `should deny a pull request in a repository of another user when createDraftPullRequest is allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"allow": ["createDraftPullRequest"]}""")
            sandbox.gitHub(answers = GITHUB_WHERE_ANOTHER_USER_OWNS_THE_REPOSITORY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh pr create -R github.com/owner/repo --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before pushing a non-default branch when pushToNonDefaultBranch is set to ask`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = """{"ask": ["pushToNonDefaultBranch"]}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push -u origin refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` would push a non-default branch. The user has chosen to approve each write like " +
                        "this one.",
            )
        }
    }

    @Test
    fun `should let a forced push through without asking when forcePushToNonDefaultBranch is allowed`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = """{"allow": ["forcePushToNonDefaultBranch"]}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --force-with-lease -u origin refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write that is listed under deny as well as under allow`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"allow": ["createDraftRelease"], "deny": ["createDraftRelease"]}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask about a write that is listed under ask as well as under allow`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"allow": ["createDraftRelease"], "ask": ["createDraftRelease"]}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should read the configuration under XDG_CONFIG_HOME when it is set`() {
        // Arrange
        Sandbox().use { sandbox ->
            val configurationHome = "${sandbox.root}/configuration"
            sandbox.write(
                path = "$configurationHome/claude-gh-admission-hook/config.json",
                text = """{"ask": ["createDraftRelease"]}""",
            )
            sandbox.environment(name = "XDG_CONFIG_HOME", value = configurationHome)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ignore XDG_CONFIG_HOME when it is a relative path`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"ask": ["createDraftRelease"]}""")
            sandbox.environment(name = "XDG_CONFIG_HOME", value = "relative")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny every write and say why when the configuration is not valid JSON`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"ask": ["createDraftRelease"]""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "The configuration of this hook could not be used, because it is not valid JSON, so every write " +
                        "is denied until the user fixes it. Tell the user.",
            )
        }
    }

    @Test
    fun `should deny every write when the configuration is not a JSON object`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """["createDraftRelease"]""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "because it is not a JSON object")
        }
    }

    @Test
    fun `should deny every write when the configuration has an unknown key`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"ask": ["createDraftRelease"], "allowed": []}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "because it has an unknown key, allowed")
        }
    }

    @Test
    fun `should deny every write when the configuration names a write this hook does not know`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"ask": ["createDraftRelease", "mergePullRequest"]}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "because ask names an unknown write, mergePullRequest",
            )
        }
    }

    @Test
    fun `should deny every write when a list in the configuration holds something other than strings`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = """{"ask": "createDraftRelease"}""")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "gh release create v1.0.0 --draft --title x"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "because ask is not a list of strings")
        }
    }

    @Test
    fun `should let a read through when the configuration is not valid`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = "not JSON")

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "gh pr list"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should say in a denial that no exception is enabled when nothing is configured`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "gh pr merge 5")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "GitHub access is read-only under this hook: every write is denied, and the user has enabled no " +
                        "exception.",
            )
        }
    }

    @Test
    fun `should list in a denial only the exceptions the user has enabled`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration = """{"allow": ["pushToNonDefaultBranch"], "deny": ["createDraftRelease"]}""",
            )

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "gh pr merge 5"))

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "GitHub access is read-only under this hook: every write is denied, and the only exceptions are " +
                        "the ones the user has enabled: pushing a non-default branch, as in `git push -u origin " +
                        "refs/heads/NON-DEFAULT-BRANCH`.",
            )
            assertFalse(actual = "release" in outcome.reason)
        }
    }
}
