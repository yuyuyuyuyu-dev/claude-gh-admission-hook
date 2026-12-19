package dev.yuyuyuyuyu.claudeghadmissionhook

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
    INHERIT("inherit"),
}

enum class Access(
    val value: String,
    val reach: String,
) {
    OWN("own", "a repository the user owns"),
    WRITABLE("writable", "a repository the user can write to"),
    ANY("any", "any repository"),
}

class Configuration(
    private val rules: Map<Write, Rule>,
    val access: Access = Access.OWN,
    val problem: String? = null,
) {
    fun ruleFor(write: Write): Rule {
        val rule = rules[write] ?: if (write.follows == null) write.whenUnlisted else Rule.INHERIT
        return if (rule == Rule.INHERIT) write.follows?.let(::ruleFor) ?: Rule.DENY else rule
    }

    fun mayLetThrough(write: Write) = listOfNotNull(write, write.follows).any { ruleFor(it) != Rule.DENY }

    val enabled get() = Write.entries.filter { ruleFor(it) != Rule.DENY }
}

fun loadConfiguration(): Configuration =
    try {
        configurationPath()?.let(::readText)?.let(::parseConfiguration) ?: Configuration(rules = emptyMap())
    } catch (invalid: InvalidConfiguration) {
        Configuration(rules = emptyMap(), problem = invalid.problem)
    }

@OptIn(ExperimentalForeignApi::class)
private fun variable(name: String) = getenv(name)?.toKString()?.takeIf { it.isNotEmpty() }

fun configurationDirectory(): String? {
    val home = variable("XDG_CONFIG_HOME")?.takeIf { it.startsWith('/') } ?: variable("HOME")?.let { "$it/.config" }
    return home?.let { "$it/$CONFIGURATION_DIRECTORY_NAME" }
}

fun configurationPath() = configurationDirectory()?.let { "$it/$FILE_NAME" }
