package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class NestedScriptWriteTest {
    @Test
    fun `should deny a write hidden in a nested shell`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"bash -c \"gh issue create --title """ +
                            """x\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write hidden in a command substitution`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"echo ${'$'}(gh repo delete """ +
                            """owner/name)"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write in a script given to a shell among other flags`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"bash -lc \"gh pr merge 5\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write in a here-document fed to a shell`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"bash <<EOF\ngh pr merge 5\nEOF"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a script piped into a shell when the command mentions gh`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"echo \"gh pr merge 5\" | bash"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`bash` is given its script on standard input here, and this command mentions gh, a git tag or " +
                        "the GitHub API outside a here-document, so what the script would run cannot be determined. " +
                        "Run the GitHub part as a command of its own.",
            )
        }
    }

    @Test
    fun `should deny a script that comes out of an expansion when the command mentions gh`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"SCRIPT='gh pr merge 5'; bash -c """ +
                            """\"${'$'}SCRIPT\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "The script given to `bash -c` comes out of a shell expansion, and this command mentions gh, a " +
                        "git tag or the GitHub API, so what the script would run cannot be determined. Write the " +
                        "script out literally.",
            )
        }
    }

    @Test
    fun `should deny an eval of an expansion when the command mentions gh`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"COMMAND='gh pr merge 5'; eval """ +
                            """\"${'$'}COMMAND\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "An argument of `eval` comes out of a shell expansion, and this command mentions gh, a git tag " +
                        "or the GitHub API, so what `eval` would run cannot be determined. Write the command out " +
                        "literally.",
            )
        }
    }

    @Test
    fun `should deny a write nested deeper than this hook reads`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"bash -c \"bash -c \\\"bash -c """ +
                            """\\\\\\\"bash -c 'bash -c \\\\\\\\\\\\\\\"gh pr merge """ +
                            """5\\\\\\\\\\\\\\\"'\\\\\\\"\\\"\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "This command mentions gh, a git tag or the GitHub API inside more nested shells and " +
                        "substitutions than this hook reads, so what it would run cannot be determined. Run the " +
                        "GitHub part as a command of its own.",
            )
        }
    }

    @Test
    fun `should deny a write on the lines after a here-document marker that is inside quotes`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"echo \"<<EOF\"\ngh pr merge 5\nEOF"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write on the lines after a here-document marker that is inside a comment`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":": # <<EOF\ngh pr merge 5\nEOF"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write on the lines after a here-document marker that is inside arithmetic`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"echo ${'$'}((1<<EOF))\ngh pr merge """ +
                            """5\nEOF"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write after a here-document whose delimiter is partly quoted`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"cat <<E'OF'\nEOF\ngh pr merge 5\nE"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write after a here-document whose delimiter is more than a name`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"cat <<A-B\nA-B\ngh pr merge 5\nA"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write after a case pattern inside a substitution`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"echo \"${'$'}(case a in a) echo """ +
                            """\"<<EOF\";; esac)\"\ngh pr merge 5\nEOF"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh pr merge` is not on this hook's allow-list of gh subcommands that only read from GitHub, so " +
                        "it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh pr merge` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }
}
