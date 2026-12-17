package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class GitTagWriteTest {
    @Test
    fun `should deny a tag listing that an unquoted expansion could turn into a new tag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git tag -l ${'$'}PATTERN"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `git tag` contains an unquoted shell expansion or pattern (${'$'}PATTERN), """ +
                        "which can turn into further arguments, so it cannot be shown that no tag is created or " +
                        "deleted. Quote it, or write it out literally.",
            )
        }
    }

    @Test
    fun `should deny a tag listing that a quoted expansion could add a flag to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git tag --contains \"${'$'}COMMIT\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `git tag` ("${'$'}COMMIT") comes out of a shell expansion and could turn out """ +
                        "to be a flag that creates or deletes a tag. Give it as --flag=value, start it with literal " +
                        "text, or write it out literally.",
            )
        }
    }

    @Test
    fun `should deny a ref update whose ref comes out of an expansion`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git update-ref \"${'$'}REF\" abc123"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `git update-ref` ("${'$'}REF") comes out of a shell expansion, so it could """ +
                        "turn out to name a ref under refs/tags/, and it cannot be shown that no tag is created. " +
                        "Write the ref out literally.",
            )
        }
    }

    @Test
    fun `should deny a fetch that writes a tag from another ref`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git fetch . HEAD:refs/tags/v1.0.0"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git fetch` was given HEAD:refs/tags/v1.0.0, which writes a ref under refs/tags/ from another " +
                        "ref and so creates a tag. Ask the user to create the tag.",
            )
        }
    }

    @Test
    fun `should deny a symbolic ref under the tag namespace`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"git symbolic-ref refs/tags/v1.0.0 """ +
                            """refs/heads/main"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git symbolic-ref` writes a ref under refs/tags/, which creates a tag without `git tag` being " +
                        "involved. Ask the user to create the tag.",
            )
        }
    }

    @Test
    fun `should deny deleting a tag with a shortened flag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git tag --del v1.0.0"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git tag` was given --delete, which creates, deletes or rewrites a tag. Listing tags is allowed " +
                        "-- `git tag -l`, `git tag --points-at`, `git describe --tags` all pass -- but making one is " +
                        "for the user to do.",
            )
        }
    }

    @Test
    fun `should deny creating a tag beside a flag that does not make git tag list`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git tag --sort=refname v1.0.0"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git tag` names a tag to create. Listing tags is allowed -- `git tag` with no argument, `git " +
                        "tag -l`, `git describe --tags` -- but creating one is for the user to do.",
            )
        }
    }

    @Test
    fun `should deny creating a tag from refs given on standard input`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"echo \"create refs/tags/v1.0.0 HEAD\" """ +
                            """| git update-ref --stdin"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git update-ref` was given --stdin, which makes it read the refs to write from standard input, " +
                        "where this hook cannot see them, so it cannot be shown that no tag is created. Name the " +
                        "refs on the command line.",
            )
        }
    }
}
