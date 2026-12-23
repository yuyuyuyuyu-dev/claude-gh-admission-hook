package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox.InitialRepository
import kotlin.test.Test
import kotlin.test.assertNull

class ConfigurationLocationTest {
    @Test
    fun `should read the configuration from the config folder in HOME by default`() {
        assertConfigurationIsRead(
            configurationPath = { "$root/home/.config/claude-gh-admission-hook/config.toml" },
            xdgConfigHome = { null },
        )
    }

    @Test
    fun `should read the configuration from XDG_CONFIG_HOME when it is set`() {
        assertConfigurationIsRead(
            configurationPath = { "$root/xdg/claude-gh-admission-hook/config.toml" },
            xdgConfigHome = { "$root/xdg" },
        )
    }
}

private fun assertConfigurationIsRead(
    configurationPath: Sandbox.() -> String,
    xdgConfigHome: Sandbox.() -> String?,
) {
    Sandbox(repository = InitialRepository.ON_A_NON_DEFAULT_BRANCH).use { sandbox ->
        sandbox.environment(name = "XDG_CONFIG_HOME", value = sandbox.xdgConfigHome())
        sandbox.write(
            path = sandbox.configurationPath(),
            text =
                """
                [github.repository.branch]
                push-non-default = "allow"
                """.trimIndent(),
        )
        val input =
            """{"cwd":"${sandbox.repositoryPath}","tool_name":"Bash","tool_input":""" +
                """{"command":"git push -u origin refs/heads/feature/x"}}"""

        val output = respond(input = input.encodeToByteArray())

        assertNull(actual = output)
    }
}
