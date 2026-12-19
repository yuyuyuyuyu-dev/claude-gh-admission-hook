package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val BRANCH_AND_TAG_PUSHES = """
[github.repository.branch]
push-non-default = "allow"

[github.repository.tag]
push = "allow"
"""
private const val TAG_PUSHES_ONLY = """
[github.repository.tag]
push = "allow"
"""
private const val EVERY_PUSH = """
[github.repository.branch]
push-non-default = "allow"
force-push-non-default = "allow"

[github.repository.tag]
push = "allow"
"""

class TagPushTest {
    @Test
    fun `should let a tag be pushed by its full name`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let every tag be pushed with --tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --tags origin"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let every tag be pushed with a refspec that names them all`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin 'refs/tags/*:refs/tags/*'"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let tags follow a branch with --follow-tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "-a", "v1.0.0", "-m", "x")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --follow-tags -u origin refs/heads/feature/x"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let tags follow a branch when the git configuration makes them follow`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("config", "push.followTags", "true")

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
    fun `should let a tag be pushed while the default branch is checked out`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let every tag be pushed with --tags while the default branch is checked out`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --tags origin"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a tag be pushed when pushing a branch is not enabled`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = TAG_PUSHES_ONLY)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should say which tag would be pushed when it asks`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [github.repository.branch]
                    push-non-default = "allow"

                    [github.repository.tag]
                    push = "ask"
                    """.trimIndent(),
            )
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`git push` names refs/tags/v1.0.0, which reaches a tag on the remote.",
            )
        }
    }

    @Test
    fun `should say which tag would be pushed when push under tag is not enabled`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin HEAD:refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` names HEAD:refs/tags/v1.0.0, which reaches a tag on the remote. This command would " +
                        "push a tag, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should deny a branch that tags follow when only push under tag is enabled`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = TAG_PUSHES_ONLY)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --follow-tags -u origin refs/heads/feature/x"),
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
    fun `should deny a push to the default branch that sends every tag along`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_THE_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --tags origin refs/heads/main"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`git push` would push to main, which is the default branch of origin.",
            )
        }
    }

    @Test
    fun `should deny a tag push that sends an empty commit`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.commit(message = "empty", allowEmpty = true)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --tags origin"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "`git push` would send an empty commit")
        }
    }

    @Test
    fun `should deny deleting a tag on the remote`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --delete origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` would delete a tag on the remote, and this hook lets no tag on the remote be " +
                        "deleted. Ask the user to delete it.",
            )
        }
    }

    @Test
    fun `should deny deleting a tag on the remote with a short flag`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push -d origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "`git push` would delete a tag on the remote")
        }
    }

    @Test
    fun `should deny deleting a tag on the remote with a refspec that has no source`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin :refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "`git push` would delete a tag on the remote")
        }
    }

    @Test
    fun `should deny forcing a tag onto the remote`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = EVERY_PUSH)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --force origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` would force tags onto the remote, so it could move a tag that is already there, and " +
                        "this hook lets no tag on the remote be moved. Push the tags without forcing, or ask the " +
                        "user to move the tag.",
            )
        }
    }

    @Test
    fun `should deny forcing a tag onto the remote with a plus sign`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = EVERY_PUSH)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin +refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "`git push` would force tags onto the remote")
        }
    }

    @Test
    fun `should deny a forced push that the git configuration makes send tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = EVERY_PUSH)
            sandbox.git("config", "push.followTags", "true")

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
                other =
                    "`git push` would be forced and would also send tags, because push.followTags is on in the git " +
                        "configuration, so it could move a tag that is already on the remote, and this hook lets no " +
                        "tag on the remote be moved.",
            )
        }
    }

    @Test
    fun `should deny pruning along with tags`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --prune --tags origin"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` was given --prune along with tags, so it could delete tags on the remote, and this " +
                        "hook lets no tag on the remote be deleted. Push the tags without --prune.",
            )
        }
    }

    @Test
    fun `should deny a pattern of tags other than every tag`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin 'refs/tags/v*'"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "`git push` names refs/tags/v*, a pattern of tags that this hook does not read. Name each tag " +
                        "in full, as in `git push origin refs/tags/TAG`, or send every tag with --tags.",
            )
        }
    }

    @Test
    fun `should deny mirroring when push under tag is enabled`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push --mirror origin"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "`git push` was given --mirror")
        }
    }

    @Test
    fun `should deny a bare name when push under tag is enabled`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)
            sandbox.git("tag", "v1.0.0")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git push origin v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`git push` names v1.0.0, and a bare name reaches a tag when a tag has that name",
            )
        }
    }

    @Test
    fun `should deny pushing a tag in the command that creates it`() {
        // Arrange
        Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
            sandbox.configure(configuration = BRANCH_AND_TAG_PUSHES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "git tag v1.0.0 && git push origin refs/tags/v1.0.0"),
                    directory = sandbox.repositoryPath,
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other =
                    "this command also may create or move a tag with `git tag`, so those commits are not there yet " +
                        "when this hook looks. Run `git push` in a call of its own.",
            )
        }
    }
}
