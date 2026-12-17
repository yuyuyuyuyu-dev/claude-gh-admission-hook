package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import io.matthewnelson.kmp.file.SysTempDir
import io.matthewnelson.kmp.file.canonicalPath2
import io.matthewnelson.kmp.file.chmod2
import io.matthewnelson.kmp.file.mkdirs2
import io.matthewnelson.kmp.file.parentFile
import io.matthewnelson.kmp.file.path
import io.matthewnelson.kmp.file.resolve
import io.matthewnelson.kmp.file.toFile
import io.matthewnelson.kmp.file.writeUtf8
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.toKString
import platform.posix.closedir
import platform.posix.getenv
import platform.posix.mkdtemp
import platform.posix.opendir
import platform.posix.readdir
import platform.posix.rmdir
import platform.posix.setenv
import platform.posix.symlink
import platform.posix.unlink
import platform.posix.unsetenv
import kotlin.test.fail

private const val OVERWRITE_EXISTING_VALUE = 1

@OptIn(ExperimentalForeignApi::class)
class Sandbox {
    private val saved = mutableMapOf<String, String?>()
    private val originalPath = getenv("PATH")?.toKString().orEmpty()
    val root = createRoot()
    private val home = "$root/home"
    private val standIns = "$root/stand-ins"

    init {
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
        changeVariable(name = name, value = value)
    }

    fun configure(configuration: String) {
        write(path = "$home/.config/claude-gh-admission-hook/config.json", text = configuration)
    }

    fun write(
        path: String,
        text: String,
    ) {
        writeFile(path = path, text = text)
    }

    fun link(
        path: String,
        target: String,
    ) {
        path.toFile().parentFile?.mkdirs2(mode = null)
        if (symlink(target, path) != 0) fail(message = "$path could not be linked to $target.")
    }

    fun gitHub(answers: List<GitHubAnswer>) {
        write(path = "$standIns/$GITHUB_ANSWERS_FILE_NAME", text = answersInJson(answers = answers))
        write(path = "$standIns/gh", text = GITHUB_STAND_IN)
        "$standIns/gh".toFile().chmod2(mode = "755")
    }

    fun workingCopy(name: String? = null): WorkingCopy {
        git(directory = root, arguments = listOfNotNull("init", "--quiet", name))
        return WorkingCopy(path = if (name == null) root else "$root/$name")
    }

    fun workingCopyWithAnOrigin(): WorkingCopy {
        git(directory = root, arguments = listOf("init", "--quiet", "--initial-branch=main", "work"))
        val work = WorkingCopy(path = "$root/work")
        work.commit(message = "x", allowEmpty = true)
        git(directory = root, arguments = listOf("clone", "--quiet", "--bare", "work", "remote.git"))
        work.git("remote", "add", "origin", "../remote.git")
        return work
    }

    fun workingCopyOnANonDefaultBranch(): WorkingCopy {
        val work = workingCopyWithAnOrigin()
        work.git("switch", "--quiet", "-c", "feature/x")
        work.write(path = "a", text = "a\n")
        work.git("add", "a")
        work.commit(message = "a")
        return work
    }

    fun close() {
        for ((name, value) in saved) {
            changeVariable(name = name, value = value)
        }
        deleteTree(path = root)
    }

    private fun changeVariable(
        name: String,
        value: String?,
    ) {
        val result = if (value == null) unsetenv(name) else setenv(name, value, OVERWRITE_EXISTING_VALUE)
        if (result != 0) fail(message = "The environment variable $name could not be changed.")
    }

    private fun createRoot(): String {
        val template = SysTempDir.resolve("claude-gh-admission-hook-XXXXXX").path
        val created =
            memScoped { mkdtemp(template.cstr.getPointer(this))?.toKString() }
                ?: fail(message = "A temporary folder could not be created in ${SysTempDir.path}.")
        return created.toFile().canonicalPath2()
    }

    private fun deleteTree(path: String) {
        if (unlink(path) == 0) return
        val directory = opendir(path) ?: return
        try {
            while (true) {
                val name = readdir(directory)?.pointed?.d_name?.toKString() ?: break
                if (name != "." && name != "..") deleteTree(path = "$path/$name")
            }
        } finally {
            closedir(directory)
        }
        rmdir(path)
    }
}

fun writeFile(
    path: String,
    text: String,
) {
    val file = path.toFile()
    file.parentFile?.mkdirs2(mode = null)
    file.writeUtf8(excl = null, text = text)
}
