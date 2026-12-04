package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import io.matthewnelson.kmp.process.Process
import io.matthewnelson.kmp.process.Stdio
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import platform.posix.getenv
import platform.posix.setenv
import platform.posix.unsetenv
import kotlin.test.fail

private const val SHELL_PATIENCE_MILLISECONDS = 60_000

class Outcome(
    val decision: String?,
    val reason: String,
)

@OptIn(ExperimentalForeignApi::class)
class Sandbox {
    private val saved = mutableMapOf<String, String?>()
    private val originalPath = getenv("PATH")?.toKString().orEmpty()
    val root = createRoot()
    private val home = "$root/home"
    private val standIns = "$root/stand-ins"

    init {
        shell(script = """mkdir -p "$1" "$2"""", arguments = listOf(home, standIns))
        environment(name = "HOME", value = home)
        environment(name = "XDG_CONFIG_HOME", value = null)
        environment(name = "GIT_CONFIG_NOSYSTEM", value = "1")
        environment(name = "PATH", value = "$standIns:$originalPath")
    }

    fun environment(
        name: String,
        value: String?,
    ) {
        if (name !in saved) saved[name] = getenv(name)?.toKString()
        if (value == null) unsetenv(name) else setenv(name, value, 1)
    }

    fun configure(configuration: String) {
        write(path = "$home/.config/claude-gh-admission-hook/config.json", text = configuration)
    }

    fun write(
        path: String,
        text: String,
    ) {
        shell(script = """mkdir -p "$(dirname "$1")" && cat > "$1"""", arguments = listOf(path), input = text)
    }

    fun gitHub(standIn: String) {
        write(path = "$standIns/gh", text = standIn)
        shell(script = """chmod +x "$1"""", arguments = listOf("$standIns/gh"))
    }

    fun arrange(script: String): String =
        shell(script = listOf("""cd "$1"""", script, "pwd").joinToString("\n"), arguments = listOf(root))
            .trim()
            .lines()
            .last()

    fun hook(
        payload: String,
        directory: String = root,
    ): Outcome {
        val given = Json.parseToJsonElement(payload).jsonObject
        val located = if ("cwd" in given) given else JsonObject(given + ("cwd" to JsonPrimitive(directory)))
        val output = respond(input = located.toString().encodeToByteArray()) ?: return Outcome(null, "")
        val decision =
            Json
                .parseToJsonElement(output)
                .jsonObject
                .getValue("hookSpecificOutput")
                .jsonObject
        return Outcome(
            decision = decision.getValue("permissionDecision").jsonPrimitive.content,
            reason = decision.getValue("permissionDecisionReason").jsonPrimitive.content,
        )
    }

    fun close() {
        for ((name, value) in saved) {
            if (value == null) unsetenv(name) else setenv(name, value, 1)
        }
        shell(script = """rm -rf "$1"""", arguments = listOf(root))
    }

    private fun createRoot() = shell(script = """cd "$(mktemp -d)" && pwd -P""").trim()

    private fun shell(
        script: String,
        arguments: List<String> = emptyList(),
        input: String? = null,
    ): String {
        val output =
            Process
                .Builder("/bin/sh")
                .args(listOf("-e", "-c", script, "sh") + arguments)
                .stdin(if (input == null) Stdio.Null else Stdio.Pipe)
                .createOutput {
                    timeoutMillis = SHELL_PATIENCE_MILLISECONDS
                    if (input != null) inputUtf8 { input }
                }
        if (output.processInfo.exitCode != 0) {
            fail("The shell script failed (${output.stderr}):\n$script")
        }
        return output.stdout
    }
}
