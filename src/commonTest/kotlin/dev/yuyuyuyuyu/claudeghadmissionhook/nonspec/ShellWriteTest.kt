package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ShellWriteTest {
    @Test
    fun `should deny a write that fetches a token to authenticate with`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -X POST -H \"Authorization: """ +
                            """Bearer ${'$'}(gh auth token)\" https://api.github.com/repos/o/r/releases"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write that authenticates from the environment`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -X POST -H \"Authorization: """ +
                            """Bearer ${'$'}GITHUB_TOKEN\" https://api.github.com/repos/o/r/releases"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a write that follows a redirection of its own`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"> /dev/null gh repo delete """ +
                            """owner/name"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh repo delete` is not on this hook's allow-list of gh subcommands that only read from GitHub, " +
                        "so it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh repo delete` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write behind env and a flag of env`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"env -i gh repo delete owner/name"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh repo delete` is not on this hook's allow-list of gh subcommands that only read from GitHub, " +
                        "so it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh repo delete` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write behind sudo and a flag of sudo`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"sudo -n gh repo delete owner/name"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh repo delete` is not on this hook's allow-list of gh subcommands that only read from GitHub, " +
                        "so it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh repo delete` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write behind a wrapper whose flag takes the name of another command`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":""" +
                            """{"command":"env -u git gh repo delete owner/name"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`gh repo delete` is not on this hook's allow-list of gh subcommands that only read from GitHub, " +
                        "so it cannot be shown to leave GitHub unchanged. Read the data with a gh command that is on " +
                        "the list, or ask the user to run this one. If `gh repo delete` really only reads, the " +
                        "allow-list in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API that an unquoted expansion could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -s ${'$'}ARGS """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `curl` contains an unquoted shell expansion or pattern (${'$'}ARGS), which """ +
                        "can turn into further arguments, so the request that would be sent to the GitHub API cannot " +
                        "be determined. Quote it, or write the request out with literal values.",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API that a quoted expansion could add a method to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -s \"${'$'}FLAG\" """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `curl` ("${'$'}FLAG") comes out of a shell expansion and is not the value of """ +
                        "a flag this hook knows, so it could turn out to be a flag that changes the request sent to " +
                        "the GitHub API. Start it with literal text, or write it out literally.",
            )
        }
    }

    @Test
    fun `should deny a push in a command that also changes the directory`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"cd ../other && git push origin HEAD"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` and git commands that may be aliases are let through only after this hook has looked " +
                        "at the git configuration they would run under and the branch that is checked out, and this " +
                        "command also changes the directory, so either could be another one by the time they run. " +
                        "Run the git command in a call of its own.",
            )
        }
    }

    @Test
    fun `should deny a push in a command that also sets a git environment variable`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"GIT_CONFIG_COUNT=1 """ +
                            """GIT_CONFIG_KEY_0=push.followTags GIT_CONFIG_VALUE_0=true git push origin HEAD"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` and git commands that may be aliases are let through only after this hook has looked " +
                        "at the git configuration they would run under and the branch that is checked out, and this " +
                        "command also sets a GIT_ environment variable, so either could be another one by the time " +
                        "they run. Run the git command in a call of its own.",
            )
        }
    }

    @Test
    fun `should deny a push in a command that also names a git configuration file`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"echo followTags=true >> .git/config; """ +
                            """git push origin HEAD"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` and git commands that may be aliases are let through only after this hook has looked " +
                        "at the git configuration they would run under and the branch that is checked out, and this " +
                        "command also names the .git directory or a git configuration file, so either could be " +
                        "another one by the time they run. Run the git command in a call of its own.",
            )
        }
    }

    @Test
    fun `should deny a write that find runs`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"find . -maxdepth 0 -exec gh pr merge 5 """ +
                            """\\;"}}""",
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
    fun `should deny a write behind a command this hook does not know to run others`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"setsid gh pr merge 5"}}""",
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
    fun `should deny a request to the GitHub API whose options curl reads from a file`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -K request.txt """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`curl` was given -K, which makes it read further options from somewhere this hook cannot see, " +
                        "so the request that would be sent to the GitHub API cannot be determined. Write the options " +
                        "out on the command line.",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API whose options wget reads from a command`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"wget -e post_data=x """ +
                            """https://api.github.com/repos/o/r/issues"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`wget` was given -e, which makes it read further options from somewhere this hook cannot see, " +
                        "so the request that would be sent to the GitHub API cannot be determined. Write the options " +
                        "out on the command line.",
            )
        }
    }

    @Test
    fun `should deny what may be a git alias in a command that also changes the directory`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"cd ../other && git p origin"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` and git commands that may be aliases are let through only after this hook has looked " +
                        "at the git configuration they would run under and the branch that is checked out, and this " +
                        "command also changes the directory, so either could be another one by the time they run. " +
                        "Run the git command in a call of its own.",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API that the options file of curl could change`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`curl` reads further options from its .curlrc file unless -q is its first argument, and those " +
                        "options could change the request sent to the GitHub API. Put -q first, as in `curl -q URL`.",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API when -q does not come first`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -s -q """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`curl` reads further options from its .curlrc file unless -q is its first argument, and those " +
                        "options could change the request sent to the GitHub API. Put -q first, as in `curl -q URL`.",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API that the options file of wget could change`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"wget """ +
                            """https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`wget` reads further options from its wgetrc file unless --no-config is given, and those " +
                        "options could change the request sent to the GitHub API. Add --no-config.",
            )
        }
    }

    @Test
    fun `should deny a push when a global flag sets the git configuration from a variable this hook cannot see`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"SETTING=true git --config-env """ +
                            """push.followTags=SETTING push origin HEAD"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` is let through only after this hook has looked at the git configuration it would run " +
                        "under, and that could not be done: `git config` failed",
            )
        }
    }

    @Test
    fun `should deny a request to the GitHub API with a flag this hook does not know`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"curl -q --variable m=DELETE """ +
                            """--expand-request '{{m}}' https://api.github.com/repos/o/r"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`curl` was given --variable, a flag this hook does not know, so the request that would be sent " +
                        "to the GitHub API cannot be determined. If --variable leaves the request a read, the flag " +
                        "table in claude-gh-admission-hook is what needs the entry.",
            )
        }
    }

    @Test
    fun `should deny a write in a command that watch is given as one argument`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"watch 'gh pr merge 5'"}}""",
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
    fun `should deny a write in a command that su is given as one argument`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"su -c 'gh pr merge 5'"}}""",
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
    fun `should deny a write when zsh is told to look gh up with =`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"=gh pr merge 5"}}""",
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
    fun `should deny a write behind noglob and a flag of gh`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"noglob gh -R owner/repo pr merge 5"}}""",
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
