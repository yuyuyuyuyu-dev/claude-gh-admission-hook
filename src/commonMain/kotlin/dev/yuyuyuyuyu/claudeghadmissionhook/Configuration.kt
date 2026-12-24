package dev.yuyuyuyuyu.claudeghadmissionhook

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.getenv

const val CONFIGURATION_DIRECTORY_NAME = "claude-gh-admission-hook"
private const val FILE_NAME = "config.toml"

enum class Policy(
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
    private val policies: Map<Write, Policy>,
    val access: Access = Access.OWN,
    val problem: String? = null,
) {
    fun policyFor(write: Write): Policy {
        val policy = policies[write] ?: if (write.follows == null) write.whenUnlisted else Policy.INHERIT
        return if (policy == Policy.INHERIT) write.follows?.let(::policyFor) ?: Policy.DENY else policy
    }

    fun mayLetThrough(write: Write) = listOfNotNull(write, write.follows).any { policyFor(it) != Policy.DENY }

    val enabled get() = Write.entries.filter { policyFor(it) != Policy.DENY }
}

fun loadConfiguration(): Configuration =
    try {
        configurationPath()?.let(::readText)?.let(::parseConfiguration) ?: Configuration(policies = emptyMap())
    } catch (invalid: InvalidConfiguration) {
        Configuration(policies = emptyMap(), problem = invalid.problem)
    }

@OptIn(ExperimentalForeignApi::class)
private fun variable(name: String) = getenv(name)?.toKString()?.takeIf { it.isNotEmpty() }

fun configurationDirectory(): String? {
    val home = variable("XDG_CONFIG_HOME")?.takeIf { it.startsWith('/') } ?: variable("HOME")?.let { "$it/.config" }
    return home?.let { "$it/$CONFIGURATION_DIRECTORY_NAME" }
}

fun configurationPath() = configurationDirectory()?.let { "$it/$FILE_NAME" }
