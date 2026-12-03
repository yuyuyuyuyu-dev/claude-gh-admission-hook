package dev.yuyuyuyuyu.claudeghadmissionhook

import io.matthewnelson.kmp.file.FileNotFoundException
import io.matthewnelson.kmp.file.IOException
import io.matthewnelson.kmp.file.readUtf8
import io.matthewnelson.kmp.file.toFile
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import platform.posix.getenv

const val CONFIGURATION_DIRECTORY_NAME = "claude-gh-admission-hook"
private const val FILE_NAME = "config.json"

enum class Rule(
    val key: String,
) {
    ALLOW("allow"),
    ASK("ask"),
    DENY("deny"),
}

private val WEAKEST_FIRST = listOf(Rule.ALLOW, Rule.ASK, Rule.DENY)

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
    val lists = parseObject(text)
    lists.keys.find { key -> Rule.entries.none { it.key == key } }?.let { throw Invalid("it has an unknown key, $it") }
    val rules = mutableMapOf<Write, Rule>()
    for (rule in WEAKEST_FIRST) {
        for (write in writesUnder(rule, lists)) rules[write] = rule
    }
    return rules
}

private fun parseObject(text: String): JsonObject {
    val root =
        try {
            Json.parseToJsonElement(text)
        } catch (_: IllegalArgumentException) {
            null
        }
    return root as? JsonObject ?: throw Invalid(if (root == null) "it is not valid JSON" else "it is not a JSON object")
}

private fun writesUnder(
    rule: Rule,
    lists: JsonObject,
): List<Write> {
    val listed = lists[rule.key] ?: return emptyList()
    val names = (listed as? JsonArray)?.map { element -> (element as? JsonPrimitive)?.takeIf { it.isString }?.content }
    if (names == null || null in names) throw Invalid("${rule.key} is not a list of strings")
    return names.filterNotNull().map { name ->
        Write.entries.find { it.setting == name } ?: throw Invalid("${rule.key} names an unknown write, $name")
    }
}
