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
import io.matthewnelson.kmp.process.Process
import io.matthewnelson.kmp.process.Stdio
import io.matthewnelson.kmp.process.changeDir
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
private const val GIT_PATIENCE_MILLISECONDS = 60_000

@OptIn(ExperimentalForeignApi::class)
class Sandbox(
    repository: InitialRepository = InitialRepository.NONE,
) : AutoCloseable {
    private val saved = mutableMapOf<String, String?>()
    private val originalPath = getenv("PATH")?.toKString().orEmpty()
    val root = createRoot()
    private val home = "$root/home"
    private val standIns = "$root/stand-ins"
    private val repositoryFolder = if (repository == InitialRepository.NONE) null else "$root/work"

    val repositoryPath: String
        get() = repositoryFolder ?: fail(message = "The sandbox was made without a repository.")

    init {
        var ready = false
        try {
            environment(name = "HOME", value = home)
            environment(name = "XDG_CONFIG_HOME", value = null)
            environment(name = "GIT_CONFIG_NOSYSTEM", value = "1")
            environment(name = "PATH", value = "$standIns:$originalPath")
            prepare(repository = repository)
            ready = true
        } finally {
            if (!ready) close()
        }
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
        val file = path.toFile()
        file.parentFile?.mkdirs2(mode = null)
        file.writeUtf8(excl = null, text = text)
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

    fun git(vararg arguments: String): String = runGit(directory = repositoryPath, arguments = arguments.toList())

    fun commit(
        message: String,
        allowEmpty: Boolean = false,
    ) {
        val options = listOfNotNull("--quiet", "--allow-empty".takeIf { allowEmpty }, "-m", message)
        git("commit", *options.toTypedArray())
    }

    override fun close() {
        for ((name, value) in saved) {
            changeVariable(name = name, value = value)
        }
        deleteTree(path = root)
    }

    private fun prepare(repository: InitialRepository) {
        when (repository) {
            InitialRepository.NONE -> {}

            InitialRepository.EMPTY -> {
                runGit(directory = root, arguments = listOf("init", "--quiet", "work"))
            }

            InitialRepository.ON_THE_DEFAULT_BRANCH -> {
                prepareOnTheDefaultBranch()
            }

            InitialRepository.ON_A_NON_DEFAULT_BRANCH -> {
                prepareOnTheDefaultBranch()
                git("switch", "--quiet", "-c", "feature/x")
                write(path = "$repositoryPath/a", text = "a\n")
                git("add", "a")
                commit(message = "a")
            }
        }
    }

    private fun prepareOnTheDefaultBranch() {
        runGit(directory = root, arguments = listOf("init", "--quiet", "--initial-branch=main", "work"))
        commit(message = "x", allowEmpty = true)
        runGit(directory = root, arguments = listOf("clone", "--quiet", "--bare", "work", "remote.git"))
        git("remote", "add", "origin", "../remote.git")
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

    private fun runGit(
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

    enum class InitialRepository {
        NONE,
        EMPTY,
        ON_THE_DEFAULT_BRANCH,
        ON_A_NON_DEFAULT_BRANCH,
    }
}
