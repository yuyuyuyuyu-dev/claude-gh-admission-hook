package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val Sandbox.configurationFolder
    get() = "$root/home/.config/claude-gh-admission-hook"

class ConfigurationWriteTest {
    @Test
    fun `should deny editing the configuration when write-configuration under hook is set to deny`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [hook]
                    write-configuration = "deny"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        editPayload(
                            tool = "Edit",
                            field = "file_path",
                            path = "${sandbox.configurationFolder}/config.toml",
                        ),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "This command would change the configuration of this hook, a write the user has not enabled.",
            )
        }
    }

    @Test
    fun `should let the configuration be edited without asking when write-configuration under hook is allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [hook]
                    write-configuration = "allow"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        editPayload(
                            tool = "Edit",
                            field = "file_path",
                            path = "${sandbox.configurationFolder}/config.toml",
                        ),
                )

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before the configuration is written where none exists yet`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload =
                editPayload(tool = "Write", field = "file_path", path = "${sandbox.configurationFolder}/config.toml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "This would change the configuration of this hook")
        }
    }

    @Test
    fun `should ask before the configuration is edited with MultiEdit`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = "")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        editPayload(
                            tool = "MultiEdit",
                            field = "file_path",
                            path = "${sandbox.configurationFolder}/config.toml",
                        ),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before a notebook in the configuration folder is edited`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload =
                editPayload(
                    tool = "NotebookEdit",
                    field = "notebook_path",
                    path = "${sandbox.configurationFolder}/notes.ipynb",
                )

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should let a file outside the configuration folder be edited`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload =
                editPayload(tool = "Edit", field = "file_path", path = "${sandbox.root}/home/.config/gh/config.yml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before the configuration is edited through a path relative to the working directory`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload =
                editPayload(
                    tool = "Edit",
                    field = "file_path",
                    path = "claude-gh-admission-hook/config.toml",
                    directory = "${sandbox.root}/home/.config",
                )

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny editing a relative path when no working directory comes with it`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = editPayload(tool = "Edit", field = "file_path", path = "config.toml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(
                charSequence = outcome.reason,
                other = "`config.toml` is a relative path and no working directory came with it",
            )
        }
    }

    @Test
    fun `should ask before the configuration is edited through a path that climbs out of another folder`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload =
                editPayload(
                    tool = "Edit",
                    field = "file_path",
                    path = "${sandbox.root}/home/.config/missing/../claude-gh-admission-hook/config.toml",
                )

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before the configuration is edited where its folder is linked from`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.write(path = "${sandbox.root}/dotfiles/hook/config.toml", text = "")
            sandbox.link(
                path = "${sandbox.root}/home/.config/claude-gh-admission-hook",
                target = "${sandbox.root}/dotfiles/hook",
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        editPayload(
                            tool = "Edit",
                            field = "file_path",
                            path = "${sandbox.root}/dotfiles/hook/config.toml",
                        ),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before the configuration is edited where the configuration file is linked from`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.write(path = "${sandbox.root}/dotfiles/hook.toml", text = "")
            sandbox.link(
                path = "${sandbox.root}/home/.config/claude-gh-admission-hook/config.toml",
                target = "${sandbox.root}/dotfiles/hook.toml",
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        editPayload(
                            tool = "Edit",
                            field = "file_path",
                            path = "${sandbox.root}/dotfiles/hook.toml",
                        ),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before the configuration is edited through a link to its folder`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(configuration = "")
            sandbox.link(
                path = "${sandbox.root}/shortcut",
                target = "${sandbox.root}/home/.config/claude-gh-admission-hook",
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        editPayload(tool = "Edit", field = "file_path", path = "${sandbox.root}/shortcut/config.toml"),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should guard the configuration folder under XDG_CONFIG_HOME when it is set`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.environment(name = "XDG_CONFIG_HOME", value = "${sandbox.root}/xdg")

            // Act
            val outcome =
                sandbox.respondTo(
                    payload =
                        editPayload(
                            tool = "Edit",
                            field = "file_path",
                            path = "${sandbox.root}/xdg/claude-gh-admission-hook/config.toml",
                        ),
                )

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a shell command that names the configuration folder even when writes to it are allowed`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.configure(
                configuration =
                    """
                    [hook]
                    write-configuration = "allow"
                    """.trimIndent(),
            )

            // Act
            val outcome =
                sandbox.respondTo(
                    payload = bashPayload(command = "echo '{}' > ~/.config/claude-gh-admission-hook/config.toml"),
                )

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
            assertContains(charSequence = outcome.reason, other = "This command names claude-gh-admission-hook")
        }
    }

    @Test
    fun `should let a shell command through that does not name the configuration folder`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "cat ~/.config/gh/config.yml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a shell command through that names a repository of the same name`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "gh pr view 2 -R github.com/owner/claude-gh-admission-hook")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a shell command through that names a clone of the same name`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "ls ~/Documents/GitHub/claude-gh-admission-hook")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should let a shell command through that names a file whose name only starts with the folder name`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "ls build/bin/claude-gh-admission-hook.kexe")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertNull(actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a shell command that names the configuration folder on its own`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "cd ~/.config && cat claude-gh-admission-hook/config.toml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a shell command that names the configuration folder under a variable`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload =
                bashPayload(command = """echo x > "${'$'}XDG_CONFIG_HOME"/claude-gh-admission-hook/config.toml""")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a shell command that names the configuration folder under a glob`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "cat ~/*/claude-gh-admission-hook/config.toml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a shell command that names the configuration folder under XDG_CONFIG_HOME written out`() {
        // Arrange
        Sandbox().use { sandbox ->
            sandbox.environment(name = "XDG_CONFIG_HOME", value = "${sandbox.root}/xdg")
            val payload = bashPayload(command = "rm ${sandbox.root}/xdg/claude-gh-admission-hook/config.toml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }

    @Test
    fun `should ask before a configuration folder is created under another letter case`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload =
                editPayload(
                    tool = "Write",
                    field = "file_path",
                    path = "${sandbox.root}/home/.Config/CLAUDE-GH-ADMISSION-HOOK/config.toml",
                )

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "ask", actual = outcome.decision)
        }
    }

    @Test
    fun `should deny a shell command that names the configuration folder under another letter case`() {
        // Arrange
        Sandbox().use { sandbox ->
            val payload = bashPayload(command = "cat > ~/.Config/CLAUDE-GH-ADMISSION-HOOK/config.toml")

            // Act
            val outcome = sandbox.respondTo(payload = payload)

            // Assert
            assertEquals(expected = "deny", actual = outcome.decision)
        }
    }
}
