package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class GitPushWriteTest {
    @Test
    fun `should deny pushing a tag refspec`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"git push origin """ +
                            """HEAD:refs/tags/v1.0.0"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny when an expansion could name the git subcommand`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git ${'$'}COMMAND"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """${'$'}COMMAND comes before the end of the git subcommand and contains a shell expansion or """ +
                        "pattern, so which subcommand git would run cannot be determined. Quote it if it is the " +
                        "value of a flag, and write the subcommand out literally.",
            )
        }
    }

    @Test
    fun `should deny when an unquoted expansion ahead of the git subcommand could name another one`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git -C ${'$'}DIR status"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """${'$'}DIR comes before the end of the git subcommand and contains a shell expansion or """ +
                        "pattern, so which subcommand git would run cannot be determined. Quote it if it is the " +
                        "value of a flag, and write the subcommand out literally.",
            )
        }
    }

    @Test
    fun `should deny a push that an unquoted expansion could add tags to`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin ${'$'}REFS"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `git push` contains an unquoted shell expansion or pattern (${'$'}REFS), """ +
                        "which can turn into further arguments, so it cannot be shown that no tag is sent to the " +
                        "remote. Quote it, or write it out literally.",
            )
        }
    }

    @Test
    fun `should deny a push whose refspec comes out of a quoted expansion`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin \"${'$'}BRANCH\""}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """An argument of `git push` ("${'$'}BRANCH") comes out of a shell expansion, so it could turn """ +
                        "out to be --tags or a refs/tags/ refspec, and it cannot be shown that no tag is sent to the " +
                        "remote. Write the remote and the branch out literally, as in `git push -u origin " +
                        "refs/heads/NON-DEFAULT-BRANCH`.",
            )
        }
    }

    @Test
    fun `should deny a push of a bare name that could be that of a tag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin v1.0.0"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` names v1.0.0, and a bare name reaches a tag when a tag has that name, so it cannot " +
                        "be shown that no tag is sent to the remote. Name the branch in full, as in `git push -u " +
                        "origin refs/heads/NON-DEFAULT-BRANCH`.",
            )
        }
    }

    @Test
    fun `should deny a push to a bare name that could be that of a tag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD:v1.0.0"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` names HEAD:v1.0.0, and a bare name reaches a tag when a tag has that name, so it " +
                        "cannot be shown that no tag is sent to the remote. Name the branch in full, as in `git push " +
                        "-u origin refs/heads/NON-DEFAULT-BRANCH`.",
            )
        }
    }

    @Test
    fun `should deny deleting a bare name on the remote that could be that of a tag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push --delete origin v1.0.0"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` names v1.0.0, and a bare name reaches a tag when a tag has that name, so it cannot " +
                        "be shown that no tag is sent to the remote. Name the branch in full, as in `git push -u " +
                        "origin refs/heads/NON-DEFAULT-BRANCH`.",
            )
        }
    }

    @Test
    fun `should deny a push when the git configuration makes every push send tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "push.followTags", "true")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` would also send tags, because push.followTags is on in the git configuration, and " +
                        "sending a tag creates it on the remote. Ask the user to push, or to turn push.followTags off.",
            )
        }
    }

    @Test
    fun `should deny a push when the git configuration makes a remote a mirror`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "remote.origin.url", "https://github.com/owner/repo")
            sandbox.git("config", "remote.origin.mirror", "true")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` could mirror every ref, tags included, because remote.origin.mirror is on in the git " +
                        "configuration. Ask the user to push.",
            )
        }
    }

    @Test
    fun `should deny a push that names nothing when the git configuration makes that a tag refspec`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "remote.origin.url", "https://github.com/owner/repo")
            sandbox.git("config", "remote.origin.push", "refs/tags/*:refs/tags/*")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` names nothing to push, and remote.origin.push in the git configuration makes that " +
                        "refs/tags/*:refs/tags/*, which does not surely reach a branch. Name what to push, as in " +
                        "`git push -u origin refs/heads/NON-DEFAULT-BRANCH`.",
            )
        }
    }

    @Test
    fun `should deny a push that names nothing when the git configuration has a branch follow a tag`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "branch.main.merge", "refs/tags/v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` names nothing to push, and branch.main.merge in the git configuration points at " +
                        "refs/tags/v1.0.0, which is not a branch. Name what to push, as in `git push -u origin " +
                        "refs/heads/NON-DEFAULT-BRANCH`.",
            )
        }
    }

    @Test
    fun `should deny a push when the command line sets the git configuration to send tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"git -c push.followTags=true push """ +
                            """origin HEAD"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` would also send tags, because push.followTags is on in the git configuration, and " +
                        "sending a tag creates it on the remote. Ask the user to push, or to turn push.followTags off.",
            )
        }
    }

    @Test
    fun `should deny a push when the directory ahead of it comes out of an expansion`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"git -C \"${'$'}DIR\" push origin """ +
                            """HEAD"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    """"${'$'}DIR" comes ahead of `git push` and out of a shell expansion, so the git """ +
                        "configuration the push would run under cannot be looked up. Write it out literally.",
            )
        }
    }

    @Test
    fun `should deny a push in a command that also changes the git configuration`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"git config push.followTags true && git """ +
                            """push origin HEAD"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` and git commands that may be aliases are let through only after this hook has looked " +
                        "at the git configuration they would run under and the branch that is checked out, and this " +
                        "command also changes the git configuration with `git config`, so either could be another " +
                        "one by the time they run. Run the git command in a call of its own.",
            )
        }
    }

    @Test
    fun `should deny a push in a command that also changes a remote`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"git remote add mirror """ +
                            """https://github.com/owner/mirror && git push mirror HEAD"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` and git commands that may be aliases are let through only after this hook has looked " +
                        "at the git configuration they would run under and the branch that is checked out, and this " +
                        "command also changes a remote with `git remote`, so either could be another one by the time " +
                        "they run. Run the git command in a call of its own.",
            )
        }
    }

    @Test
    fun `should deny sending refs with the plumbing under git push`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":""" +
                            """{"command":"git send-pack origin refs/heads/main"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git send-pack` sends refs to a remote the way `git push` does, and this hook only reads `git " +
                        "push`, so it cannot be shown that no tag is sent. Use `git push`.",
            )
        }
    }

    @Test
    fun `should deny a git alias that pushes tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "alias.p", "push --tags")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git p origin"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` was given --tags, which sends tags to the remote and so creates them there. Push the " +
                        "branch on its own, and ask the user to push tags.",
            )
        }
    }

    @Test
    fun `should deny a git alias that runs a write with gh`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "alias.m", "!gh pr merge")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git m 5"}}""",
                    directory = sandbox.repositoryPath,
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
    fun `should deny a git alias that the command line defines to push tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":{"command":"git -c alias.p='push --tags' p """ +
                            """origin"}}""",
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` was given --tags, which sends tags to the remote and so creates them there. Push the " +
                        "branch on its own, and ask the user to push tags.",
            )
        }
    }

    @Test
    fun `should deny a push when the text after a`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":""" +
                            """{"command":"git push -u origin HEAD # first push"}}""",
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
    fun `should deny pushing tags with a shortened flag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push origin HEAD --tag"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` was given --tags, which sends tags to the remote and so creates them there. Push the " +
                        "branch on its own, and ask the user to push tags.",
            )
        }
    }

    @Test
    fun `should deny mirroring with a shortened flag`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git push --mirro origin"}}""",
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` was given --mirror, which sends tags to the remote and so creates them there. Push " +
                        "the branch on its own, and ask the user to push tags.",
            )
        }
    }

    @Test
    fun `should deny creating a tag after a global flag that takes the next word`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        """{"tool_name":"Bash","tool_input":""" +
                            """{"command":"git --config-env a.b=HOME tag v1.0.0"}}""",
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
    fun `should deny a git alias that a subsection defines`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "alias.sub.command", "!gh pr merge")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git sub 5"}}""",
                    directory = sandbox.repositoryPath,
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
    fun `should deny a git alias whose name has a dot in it`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "alias.dotted.name.command", "!gh pr merge 5")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = """{"tool_name":"Bash","tool_input":{"command":"git dotted.name"}}""",
                    directory = sandbox.repositoryPath,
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
    fun `should deny a push by the git configuration of the directory the payload names`() {
        // Arrange
        Sandbox(repository = InitialRepository.EMPTY).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("config", "push.followTags", "true")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin HEAD"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` would also send tags, because push.followTags is on in the git configuration, and " +
                        "sending a tag creates it on the remote. Ask the user to push, or to turn push.followTags off.",
            )
        }
    }

    @Test
    fun `should deny a push when the git configuration cannot be looked up`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            val payload =
                """{"tool_name":"Bash","cwd":"/no/such/directory","tool_input":{"command":"git push origin HEAD"}}"""

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` is let through only after this hook has looked at the git configuration it would run " +
                        "under, and that could not be done: `git config` could not be started",
            )
        }
    }
}
