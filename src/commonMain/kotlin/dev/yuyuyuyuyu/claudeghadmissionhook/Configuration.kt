package dev.yuyuyuyuyu.claudeghadmissionhook

import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.parsers.TomlParser
import com.akuleshov7.ktoml.tree.nodes.TableType
import com.akuleshov7.ktoml.tree.nodes.TomlFile
import com.akuleshov7.ktoml.tree.nodes.TomlKeyValuePrimitive
import com.akuleshov7.ktoml.tree.nodes.TomlNode
import com.akuleshov7.ktoml.tree.nodes.TomlStubEmptyNode
import com.akuleshov7.ktoml.tree.nodes.TomlTable
import com.akuleshov7.ktoml.tree.nodes.pairs.values.TomlBasicString
import com.akuleshov7.ktoml.tree.nodes.pairs.values.TomlLiteralString
import io.matthewnelson.kmp.file.FileNotFoundException
import io.matthewnelson.kmp.file.IOException
import io.matthewnelson.kmp.file.readUtf8
import io.matthewnelson.kmp.file.toFile
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.getenv

const val CONFIGURATION_DIRECTORY_NAME = "claude-gh-admission-hook"
private const val FILE_NAME = "config.toml"

enum class Rule(
    val value: String,
) {
    ALLOW("allow"),
    ASK("ask"),
    DENY("deny"),
}

class Configuration(
    private val rules: Map<Write, Rule>,
    val problem: String? = null,
) {
    fun ruleFor(write: Write) = rules[write] ?: write.whenUnlisted

    val enabled get() = Write.entries.filter { ruleFor(it) != Rule.DENY }
}

private class Invalid(
    val problem: String,
    cause: Throwable? = null,
) : Exception(problem, cause)

fun loadConfiguration(): Configuration =
    try {
        Configuration(rules = configurationPath()?.let(::readText)?.let(::parseRules).orEmpty())
    } catch (invalid: Invalid) {
        Configuration(rules = emptyMap(), problem = invalid.problem)
    }

@OptIn(ExperimentalForeignApi::class)
private fun variable(name: String) = getenv(name)?.toKString()?.takeIf { it.isNotEmpty() }

fun configurationDirectory(): String? {
    val home = variable("XDG_CONFIG_HOME")?.takeIf { it.startsWith('/') } ?: variable("HOME")?.let { "$it/.config" }
    return home?.let { "$it/$CONFIGURATION_DIRECTORY_NAME" }
}

fun configurationPath() = configurationDirectory()?.let { "$it/$FILE_NAME" }

private fun readText(path: String): String? =
    try {
        path.toFile().readUtf8()
    } catch (_: FileNotFoundException) {
        null
    } catch (error: IOException) {
        throw Invalid("it could not be read (${error.message})", error)
    }

private fun parseRules(text: String): Map<Write, Rule> {
    val settings = settingsUnder(node = parseToml(text), key = emptyList())
    settings
        .groupingBy { it.first }
        .eachCount()
        .entries
        .find { it.value > 1 }
        ?.let { throw Invalid("${it.key.dotted()} is set more than once") }
    return settings.associate { (key, node) -> writeAt(key) to ruleIn(key, node) }
}

private fun parseToml(text: String): TomlFile =
    try {
        TomlParser(TomlInputConfig.compliant()).parseString(text)
    } catch (error: IllegalArgumentException) {
        throw Invalid("it is not valid TOML (${error.message})", error)
    }

private fun settingsUnder(
    node: TomlNode,
    key: List<String>,
): List<Pair<List<String>, TomlNode>> =
    node.children.flatMap { child ->
        when {
            child is TomlStubEmptyNode -> {
                emptyList()
            }

            child is TomlTable && child.type == TableType.PRIMITIVE -> {
                settingsUnder(node = child, key = key + child.name)
            }

            else -> {
                listOf(key + child.name to child)
            }
        }
    }

private fun writeAt(key: List<String>): Write {
    if (key.size < 2) throw Invalid("${key.dotted()} is not under a group")
    return Write.entries.find { it.key == key } ?: throw Invalid("it names an unknown setting, ${key.dotted()}")
}

private fun ruleIn(
    key: List<String>,
    node: TomlNode,
): Rule {
    val value = (node as? TomlKeyValuePrimitive)?.value
    val text = (value as? TomlBasicString ?: value as? TomlLiteralString)?.content
    return Rule.entries.find { it.value == text }
        ?: throw Invalid("${key.dotted()} is not one of ${Rule.entries.joinToString { "\"${it.value}\"" }}")
}

private fun List<String>.dotted() = joinToString(".")
