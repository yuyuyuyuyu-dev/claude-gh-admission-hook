package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import io.matthewnelson.kmp.file.toFile
import io.matthewnelson.kmp.process.Process
import io.matthewnelson.kmp.process.Stdio
import io.matthewnelson.kmp.process.changeDir
import kotlin.test.fail

private const val GIT_PATIENCE_MILLISECONDS = 60_000

class WorkingCopy(
    val path: String,
) {
    fun git(vararg arguments: String): String = git(directory = path, arguments = arguments.toList())

    fun write(
        path: String,
        text: String,
    ) {
        writeFile(path = "${this.path}/$path", text = text)
    }

    fun commit(
        message: String,
        allowEmpty: Boolean = false,
    ) {
        git(*listOfNotNull("commit", "--quiet", "--allow-empty".takeIf { allowEmpty }, "-m", message).toTypedArray())
    }
}

fun git(
    directory: String,
    arguments: List<String>,
): String {
    val output =
        Process
            .Builder("git")
            .args(arguments)
            .changeDir(directory.toFile())
            .environment {
                put("GIT_AUTHOR_NAME", "x")
                put("GIT_AUTHOR_EMAIL", "x@example.com")
                put("GIT_COMMITTER_NAME", "x")
                put("GIT_COMMITTER_EMAIL", "x@example.com")
            }.stdin(Stdio.Null)
            .createOutput { timeoutMillis = GIT_PATIENCE_MILLISECONDS }
    if (output.processInfo.exitCode != 0) {
        fail(message = "git ${arguments.joinToString(separator = " ")} failed in $directory (${output.stderr}).")
    }
    return output.stdout
}
