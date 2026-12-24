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

private val ACCESS_KEY = listOf("github", "repository", "access")

class InvalidConfiguration(
    val problem: String,
    cause: Throwable? = null,
) : Exception(problem, cause)

fun readText(path: String): String? =
    try {
        path.toFile().readUtf8()
    } catch (_: FileNotFoundException) {
        null
    } catch (error: IOException) {
        throw InvalidConfiguration("it could not be read (${error.message})", error)
    }

fun parseConfiguration(text: String): Configuration {
    val settings = settingsUnder(node = parseToml(text), key = emptyList())
    settings
        .groupingBy { it.first }
        .eachCount()
        .entries
        .find { it.value > 1 }
        ?.let { throw InvalidConfiguration("${it.key.dotted()} is set more than once") }
    val (access, policies) = settings.partition { (key, _) -> key == ACCESS_KEY }
    return Configuration(
        policies =
            policies.associate { (key, node) ->
                writeAt(key).let { write -> write to policyIn(key, node, write) }
            },
        access = access.singleOrNull()?.let { (key, node) -> accessIn(key, node) } ?: Access.OWN,
    )
}

private fun parseToml(text: String): TomlFile =
    try {
        TomlParser(TomlInputConfig.compliant()).parseString(text)
    } catch (error: IllegalArgumentException) {
        throw InvalidConfiguration("it is not valid TOML (${error.message})", error)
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
    if (key.size < 2) throw InvalidConfiguration("${key.dotted()} is not under a group")
    return Write.entries.find { it.key == key }
        ?: throw InvalidConfiguration("it names an unknown setting, ${key.dotted()}")
}

private fun policyIn(
    key: List<String>,
    node: TomlNode,
    write: Write,
): Policy {
    val choices = Policy.entries.filter { it != Policy.INHERIT || write.follows != null }
    return choices.find { it.value == textIn(node) }
        ?: throw InvalidConfiguration("${key.dotted()} is not one of ${quoted(choices.map { it.value })}")
}

private fun accessIn(
    key: List<String>,
    node: TomlNode,
): Access =
    Access.entries.find { it.value == textIn(node) }
        ?: throw InvalidConfiguration("${key.dotted()} is not one of ${quoted(Access.entries.map { it.value })}")

private fun textIn(node: TomlNode): String? {
    val value = (node as? TomlKeyValuePrimitive)?.value
    return (value as? TomlBasicString ?: value as? TomlLiteralString)?.content as? String
}

private fun quoted(values: List<String>) = values.joinToString { "\"$it\"" }

private fun List<String>.dotted() = joinToString(".")
