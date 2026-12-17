package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ReleaseEditTest {
    @Test
    fun `should ask when the edit is hidden in a nested shell`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"bash -c \"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --notes x\""}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when the repository is named before the subcommand`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh -R github.com/owner/repo release """ +
                            """edit v1.0.0 --title x"}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when a redirection follows the command`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --notes x 2>&1"}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask when the draft is named by the name GitHub gives it`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_NAMED_UNTAGGED)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit """ +
                            """untagged-0123456789abcdef0123 -R github.com/owner/repo --notes x"}}""",
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny editing a published release`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_PUBLISHED_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --notes x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "Release v1.0.0 in github.com/owner/repo is published",
            )
        }
    }

    @Test
    fun `should deny when a published release shares the tag of the draft`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_AND_A_PUBLISHED_RELEASE_UNDER_ONE_TAG)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --notes x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should name the draft by the name GitHub gives it when a published release shares its tag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_AND_A_PUBLISHED_RELEASE_UNDER_ONE_TAG)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --notes x"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other =
                    "To edit that draft, name it that way: here that is `gh release edit " +
                        "untagged-0123456789abcdef0123 -R github.com/owner/repo`, with the other arguments as they " +
                        "are.",
            )
        }
    }

    @Test
    fun `should deny rather than wait when GitHub does not answer`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_THAT_DOES_NOT_ANSWER)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --notes x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny publishing the draft`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --draft=false"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when the repository is not named`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 --notes x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when the repository is named without its host`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R owner/repo """ +
                            """--notes x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should say how to name in full a repository given by its URL`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """https://github.com/owner/repo.git --notes x"}}""",
                )

            // Assert
            assertContains(
                charSequence = outcome.reason,
                other = "Here that is -R github.com/owner/repo.",
            )
        }
    }

    @Test
    fun `should deny when the tag comes out of an expansion`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit \"${'$'}TAG\" -R """ +
                            """github.com/owner/repo --notes x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a flag GitHub has not shipped yet`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh release edit v1.0.0 -R """ +
                            """github.com/owner/repo --some-future-flag x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should say how to edit a draft that shares the tag of a published release`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_PUBLISHED_RELEASE_AND_A_DRAFT_UNDER_ITS_TAG)
            val denial =
                sandbox.respondTo(
                    payload =
                        bashPayload(command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x"),
                )
            val command = commandIn(reason = denial.reason, introduction = "here that is")

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "$command --notes x"))

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny editing a release it cannot find`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_RELEASE)
            val payload =
                bashPayload(command = "gh release edit no-such-release -R github.com/owner/repo --notes x")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "whether no-such-release in github.com/owner/repo is one could not be found out: `gh release " +
                        "view` failed (release not found)",
            )
        }
    }

    @Test
    fun `should ask about the edit a denial gives when a published release shares the tag of the draft`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.gitHub(answers = GITHUB_WITH_A_DRAFT_AND_A_PUBLISHED_RELEASE_UNDER_ONE_TAG)
            val denial =
                sandbox.respondTo(
                    payload =
                        bashPayload(command = "gh release edit v1.0.0 -R github.com/owner/repo --notes x"),
                )
            val command = commandIn(reason = denial.reason, introduction = "here that is")

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "$command --notes x"))

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }
}
