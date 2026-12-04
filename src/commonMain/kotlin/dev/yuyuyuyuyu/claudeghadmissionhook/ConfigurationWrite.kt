package dev.yuyuyuyuyu.claudeghadmissionhook

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.free
import platform.posix.realpath

val EDITED_PATH_FIELDS =
    mapOf(
        "Write" to "file_path",
        "Edit" to "file_path",
        "MultiEdit" to "file_path",
        "NotebookEdit" to "notebook_path",
    )

fun checkEditedFile(
    path: String,
    directory: String?,
): Verdict? =
    when {
        path.startsWith('/') -> {
            checkEditedPath(absolute = path)
        }

        directory != null -> {
            checkEditedPath(absolute = "$directory/$path")
        }

        else -> {
            Verdict.Deny(
                "`$path` is a relative path and no working directory came with it, so it cannot be shown to lie " +
                    "outside the folder that holds the configuration of this hook. Give the path in full.",
            )
        }
    }

private fun checkEditedPath(absolute: String): Verdict? {
    val folder = configurationDirectory()?.let(::canonical) ?: return null
    val file = configurationPath()?.let(::canonical)
    val edited = canonical(absolute)
    val changesConfiguration =
        edited.equals(folder, ignoreCase = true) ||
            edited.startsWith("$folder/", ignoreCase = true) ||
            edited.equals(file, ignoreCase = true)
    return if (changesConfiguration) {
        Verdict.Writes(
            Write.WRITE_CONFIGURATION,
            Verdict.Exempted(
                Write.WRITE_CONFIGURATION,
                "This would change the configuration of this hook, which decides what Claude may write to GitHub.",
            ),
        )
    } else {
        null
    }
}

private val NAME_CHARACTER = Regex("[A-Za-z0-9._-]")
private const val WORD_BOUNDARIES = """;|&()<>="'"""
private const val EXPANSION_CHARACTERS = "$`*?[{"
private val FOLDERS_RELATIVE_TO_ELSEWHERE = listOf(".config", ".", "..")

fun checkNamedConfiguration(command: String): Verdict? {
    val configurationHome = configurationDirectory()?.substringBeforeLast('/')
    val named =
        Regex(Regex.escape(CONFIGURATION_DIRECTORY_NAME), RegexOption.IGNORE_CASE).findAll(command).any {
            mayPointAtConfiguration(
                before = command.take(it.range.first),
                after = command.getOrNull(it.range.last + 1),
                configurationHome = configurationHome,
            )
        }
    return if (named) {
        Verdict.Deny(
            "This command names $CONFIGURATION_DIRECTORY_NAME where it could be the folder that holds the " +
                "configuration of this hook, so it could change that configuration, and a shell command that could " +
                "is denied. To change the configuration, edit it with a file editing tool such as Edit, which goes " +
                "as the user has chosen.",
        )
    } else {
        null
    }
}

private fun mayPointAtConfiguration(
    before: String,
    after: Char?,
    configurationHome: String?,
): Boolean {
    val previous = before.lastOrNull()
    return when {
        after != null && NAME_CHARACTER.matches(after.toString()) -> false
        previous == null -> true
        previous == '/' -> mayBeConfigurationHome(parent = before.dropLast(1), configurationHome = configurationHome)
        else -> !NAME_CHARACTER.matches(previous.toString())
    }
}

private fun mayBeConfigurationHome(
    parent: String,
    configurationHome: String?,
): Boolean {
    val trimmed = parent.trimEnd('"', '\'')
    val folder = trimmed.substringAfterLast('/').takeLastWhile { !it.isWhitespace() && it !in WORD_BOUNDARIES }
    return FOLDERS_RELATIVE_TO_ELSEWHERE.any { it.equals(folder, ignoreCase = true) } ||
        folder.any { it in EXPANSION_CHARACTERS } ||
        (configurationHome != null && trimmed.endsWith(configurationHome, ignoreCase = true))
}

private fun canonical(path: String): String {
    val components = path.split('/').filter { it.isNotEmpty() && it != "." }
    for (kept in components.size downTo 1) {
        val real = realPath("/" + components.take(kept).joinToString("/")) ?: continue
        return joined(base = real, rest = components.drop(kept))
    }
    return joined(base = "/", rest = components)
}

private fun joined(
    base: String,
    rest: List<String>,
): String {
    val parts = base.split('/').filter { it.isNotEmpty() }.toMutableList()
    for (part in rest) {
        if (part == "..") parts.removeLastOrNull() else parts += part
    }
    return "/" + parts.joinToString("/")
}

@OptIn(ExperimentalForeignApi::class)
private fun realPath(path: String): String? {
    val resolved = realpath(path, null) ?: return null
    return try {
        resolved.toKString()
    } finally {
        free(resolved)
    }
}
