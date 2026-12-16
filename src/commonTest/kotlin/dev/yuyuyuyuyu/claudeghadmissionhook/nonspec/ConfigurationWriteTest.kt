package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConfigurationWriteTest {
    private val sandbox = Sandbox()
    private val folder = "${sandbox.root}/home/.config/claude-gh-admission-hook"

    @AfterTest
    fun cleanUp() = sandbox.close()

    @Test
    fun `should deny editing the configuration when writeConfiguration is listed under deny`() {
        // Arrange
        sandbox.configure(configuration = """{"deny": ["writeConfiguration"]}""")

        // Act
        val outcome =
            sandbox.respondTo(payload = editPayload(tool = "Edit", field = "file_path", path = "$folder/config.json"))

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other = "This command would change the configuration of this hook, a write the user has not enabled.",
        )
    }

    @Test
    fun `should let the configuration be edited without asking when writeConfiguration is allowed`() {
        // Arrange
        sandbox.configure(configuration = """{"allow": ["writeConfiguration"]}""")

        // Act
        val outcome =
            sandbox.respondTo(payload = editPayload(tool = "Edit", field = "file_path", path = "$folder/config.json"))

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should ask before the configuration is written where none exists yet`() {
        // Arrange
        val payload = editPayload(tool = "Write", field = "file_path", path = "$folder/config.json")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
        assertContains(charSequence = outcome.reason, other = "This would change the configuration of this hook")
    }

    @Test
    fun `should ask before the configuration is edited with MultiEdit`() {
        // Arrange
        sandbox.configure(configuration = "{}")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = editPayload(tool = "MultiEdit", field = "file_path", path = "$folder/config.json"),
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask before a notebook in the configuration folder is edited`() {
        // Arrange
        val payload = editPayload(tool = "NotebookEdit", field = "notebook_path", path = "$folder/notes.ipynb")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should let a file outside the configuration folder be edited`() {
        // Arrange
        val payload =
            editPayload(tool = "Edit", field = "file_path", path = "${sandbox.root}/home/.config/gh/config.yml")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should ask before the configuration is edited through a path relative to the working directory`() {
        // Arrange
        val payload =
            editPayload(
                tool = "Edit",
                field = "file_path",
                path = "claude-gh-admission-hook/config.json",
                directory = "${sandbox.root}/home/.config",
            )

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should deny editing a relative path when no working directory comes with it`() {
        // Arrange
        val payload = editPayload(tool = "Edit", field = "file_path", path = "config.json")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(
            charSequence = outcome.reason,
            other = "`config.json` is a relative path and no working directory came with it",
        )
    }

    @Test
    fun `should ask before the configuration is edited through a path that climbs out of another folder`() {
        // Arrange
        val payload =
            editPayload(
                tool = "Edit",
                field = "file_path",
                path = "${sandbox.root}/home/.config/missing/../claude-gh-admission-hook/config.json",
            )

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask before the configuration is edited where its folder is linked from`() {
        // Arrange
        sandbox.arrange(
            script =
                """
                mkdir -p dotfiles/hook home/.config
                echo '{}' > dotfiles/hook/config.json
                ln -s "${'$'}PWD/dotfiles/hook" home/.config/claude-gh-admission-hook
                """.trimIndent(),
        )

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    editPayload(tool = "Edit", field = "file_path", path = "${sandbox.root}/dotfiles/hook/config.json"),
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask before the configuration is edited where the configuration file is linked from`() {
        // Arrange
        sandbox.arrange(
            script =
                """
                mkdir -p dotfiles home/.config/claude-gh-admission-hook
                echo '{}' > dotfiles/hook.json
                ln -s "${'$'}PWD/dotfiles/hook.json" home/.config/claude-gh-admission-hook/config.json
                """.trimIndent(),
        )

        // Act
        val outcome =
            sandbox.respondTo(
                payload = editPayload(tool = "Edit", field = "file_path", path = "${sandbox.root}/dotfiles/hook.json"),
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should ask before the configuration is edited through a link to its folder`() {
        // Arrange
        sandbox.configure(configuration = "{}")
        sandbox.arrange(script = """ln -s "${'$'}PWD/home/.config/claude-gh-admission-hook" shortcut""")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    editPayload(tool = "Edit", field = "file_path", path = "${sandbox.root}/shortcut/config.json"),
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should guard the configuration folder under XDG_CONFIG_HOME when it is set`() {
        // Arrange
        sandbox.environment(name = "XDG_CONFIG_HOME", value = "${sandbox.root}/xdg")

        // Act
        val outcome =
            sandbox.respondTo(
                payload =
                    editPayload(
                        tool = "Edit",
                        field = "file_path",
                        path = "${sandbox.root}/xdg/claude-gh-admission-hook/config.json",
                    ),
            )

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should deny a shell command that names the configuration folder even when writeConfiguration is allowed`() {
        // Arrange
        sandbox.configure(configuration = """{"allow": ["writeConfiguration"]}""")

        // Act
        val outcome =
            sandbox.respondTo(
                payload = bashPayload(command = "echo '{}' > ~/.config/claude-gh-admission-hook/config.json"),
            )

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
        assertContains(charSequence = outcome.reason, other = "This command names claude-gh-admission-hook")
    }

    @Test
    fun `should let a shell command through that does not name the configuration folder`() {
        // Arrange
        val payload = bashPayload(command = "cat ~/.config/gh/config.yml")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should let a shell command through that names a repository of the same name`() {
        // Arrange
        val payload = bashPayload(command = "gh pr view 2 -R github.com/owner/claude-gh-admission-hook")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should let a shell command through that names a clone of the same name`() {
        // Arrange
        val payload = bashPayload(command = "ls ~/Documents/GitHub/claude-gh-admission-hook")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should let a shell command through that names a file whose name only starts with the folder name`() {
        // Arrange
        val payload = bashPayload(command = "ls build/bin/claude-gh-admission-hook.kexe")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertNull(actual = outcome.decision)
    }

    @Test
    fun `should deny a shell command that names the configuration folder on its own`() {
        // Arrange
        val payload = bashPayload(command = "cd ~/.config && cat claude-gh-admission-hook/config.json")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a shell command that names the configuration folder under a variable`() {
        // Arrange
        val payload = bashPayload(command = """echo x > "${'$'}XDG_CONFIG_HOME"/claude-gh-admission-hook/config.json""")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a shell command that names the configuration folder under a glob`() {
        // Arrange
        val payload = bashPayload(command = "cat ~/*/claude-gh-admission-hook/config.json")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should deny a shell command that names the configuration folder under XDG_CONFIG_HOME written out`() {
        // Arrange
        sandbox.environment(name = "XDG_CONFIG_HOME", value = "${sandbox.root}/xdg")
        val payload = bashPayload(command = "rm ${sandbox.root}/xdg/claude-gh-admission-hook/config.json")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }

    @Test
    fun `should ask before a configuration folder is created under another letter case`() {
        // Arrange
        val payload =
            editPayload(
                tool = "Write",
                field = "file_path",
                path = "${sandbox.root}/home/.Config/CLAUDE-GH-ADMISSION-HOOK/config.json",
            )

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "ask", actual = outcome.decision)
    }

    @Test
    fun `should deny a shell command that names the configuration folder under another letter case`() {
        // Arrange
        val payload = bashPayload(command = "cat > ~/.Config/CLAUDE-GH-ADMISSION-HOOK/config.json")

        // Act
        val outcome = sandbox.respondTo(payload = payload)

        // Assert
        assertEquals(expected = "deny", actual = outcome.decision)
    }
}
