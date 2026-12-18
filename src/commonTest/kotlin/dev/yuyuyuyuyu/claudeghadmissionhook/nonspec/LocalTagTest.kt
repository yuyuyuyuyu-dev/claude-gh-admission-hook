package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertNull

class LocalTagTest {
    @Test
    fun `should let a tag be created`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "git tag v1.0.0"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let an annotated tag be created`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "git tag -a v1.0.0 -m x"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a tag be moved`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "git tag -f v1.0.0 HEAD~1"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a tag be deleted`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "git tag -d v1.0.0"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a tag be created with a name that comes out of an expansion`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "git tag ${'$'}NAME"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a tag be written with git update-ref`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "git update-ref refs/tags/v1.0.0 HEAD"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let tags be written from standard input with git update-ref`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = """echo "create refs/tags/v1.0.0 HEAD" | git update-ref --stdin"""),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a fetch write a tag from another ref`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = EVERY_WRITE_AS_IN_DOTFILES)

            // Act
            val outcome = sandbox.respondTo(payload = bashPayload(command = "git fetch . HEAD:refs/tags/v1.0.0"))

            // Assert
            assertNull(actual = outcome.decision)
        }
    }
}
