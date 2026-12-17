package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class GhApiWriteTest {
    @Test
    fun `should deny a REST API write that only its fields imply`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"gh api /repos/o/r/issues -f title=x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a GraphQL mutation`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api graphql -f """ +
                            """query=mutation{addComment}"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write whose method a comment seems to turn into a read`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api -X DELETE """ +
                            """repos/o/r/git/refs/heads/x # -X GET"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh api` would send DELETE, which is not a read and can change GitHub state. Only GET and HEAD " +
                        "are allowed here.",
            )
        }
    }

    @Test
    fun `should deny a write whose method only a shell that reads comments would drop`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api repos/o/r/git/refs/heads/x # -X """ +
                            """DELETE"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This command has a # in it, and when the text after the # is read as arguments rather than as a " +
                        "comment, the command is one this hook denies. Run it without the comment.",
            )
        }
    }

    @Test
    fun `should deny a request that an unquoted command substitution could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api ${'$'}(echo -X DELETE) """ +
                            """repos/o/r/git/refs/heads/x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `gh api` contains an unquoted shell expansion or pattern (${'$'}(...)), """ +
                        "which can turn into further arguments, so the request that would actually be sent cannot be " +
                        "determined. Quote it, or write the request out with literal values.",
            )
        }
    }

    @Test
    fun `should deny a request that a command substitution in backticks could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api `echo -X DELETE` """ +
                            """repos/o/r/git/refs/heads/x"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `gh api` contains an unquoted shell expansion or pattern (${'$'}(...)), """ +
                        "which can turn into further arguments, so the request that would actually be sent cannot be " +
                        "determined. Quote it, or write the request out with literal values.",
            )
        }
    }

    @Test
    fun `should deny a write that a brace expansion unfolds into`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api """ +
                            """{-XDELETE,repos/o/r/git/refs/heads/x}"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "An argument of `gh api` contains an unquoted shell expansion or pattern " +
                        "({-XDELETE,repos/o/r/git/refs/heads/x}), which can turn into further arguments, so the " +
                        "request that would actually be sent cannot be determined. Quote it, or write the request " +
                        "out with literal values.",
            )
        }
    }

    @Test
    fun `should deny a request that a filename pattern could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api repos/o/r/git/refs/heads/x """ +
                            """-?DELETE"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "An argument of `gh api` contains an unquoted shell expansion or pattern (-?DELETE), which can " +
                        "turn into further arguments, so the request that would actually be sent cannot be " +
                        "determined. Quote it, or write the request out with literal values.",
            )
        }
    }

    @Test
    fun `should deny a write whose method follows a redirection`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api repos/o/r/git/refs/heads/x > """ +
                            """/dev/null -X DELETE"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh api` would send DELETE, which is not a read and can change GitHub state. Only GET and HEAD " +
                        "are allowed here.",
            )
        }
    }

    @Test
    fun `should deny a write whose method follows a process substitution`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api repos/o/r/git/refs/heads/x """ +
                            """<(true) -X DELETE"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `gh api` contains an unquoted shell expansion or pattern (${'$'}(...)), """ +
                        "which can turn into further arguments, so the request that would actually be sent cannot be " +
                        "determined. Quote it, or write the request out with literal values.",
            )
        }
    }

    @Test
    fun `should deny a request that a quoted expansion could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api repos/o/r/git/refs/heads/x """ +
                            """\"${'$'}FLAG\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `gh api` ("${'$'}FLAG") comes out of a shell expansion and is not the value """ +
                        "of a flag, so it could turn out to be a flag that changes the request. Start it with " +
                        "literal text, or write it out literally.",
            )
        }
    }

    @Test
    fun `should deny a GraphQL query that comes out of a shell expansion`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api graphql -f """ +
                            """query=\"${'$'}QUERY\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "A field of `gh api graphql` comes out of a shell expansion and could be the query, so the query " +
                        "cannot be shown to be free of mutations. Write the query out literally, and pass what " +
                        "varies as a GraphQL variable with -F.",
            )
        }
    }

    @Test
    fun `should deny a GraphQL field that a shell expansion could make the query`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"gh api graphql -f """ +
                            """query=query{viewer{login}} -f \"${'$'}FIELD\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "A field of `gh api graphql` comes out of a shell expansion and could be the query, so the query " +
                        "cannot be shown to be free of mutations. Write the query out literally, and pass what " +
                        "varies as a GraphQL variable with -F.",
            )
        }
    }
}
