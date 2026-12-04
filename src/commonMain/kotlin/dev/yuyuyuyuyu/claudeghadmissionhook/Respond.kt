package dev.yuyuyuyuyu.claudeghadmissionhook

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

fun respond(input: ByteArray): String? {
    val payload = decode(input)?.let(::parse)
    val verdicts = payload?.let(::verdicts)
    val decision = Decision(directory = payload?.field("cwd")?.text(), configuration = loadConfiguration())
    return verdicts?.let { decision.make(it) }?.let { (permission, reason) ->
        buildJsonObject {
            putJsonObject("hookSpecificOutput") {
                put("hookEventName", "PreToolUse")
                put("permissionDecision", permission)
                put("permissionDecisionReason", reason)
            }
        }.toString()
    }
}

private fun decode(input: ByteArray) =
    try {
        input.decodeToString(throwOnInvalidSequence = true)
    } catch (_: CharacterCodingException) {
        null
    }

private fun parse(payload: String) =
    try {
        Json.parseToJsonElement(payload)
    } catch (_: IllegalArgumentException) {
        null
    }

private fun JsonElement.field(name: String) = (this as? JsonObject)?.get(name)

private fun JsonElement.text() = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun verdicts(payload: JsonElement): List<Verdict>? {
    val name = payload.field("tool_name")?.text().orEmpty()
    val tool = checkTool(name)
    val input = payload.field("tool_input")
    val edited = EDITED_PATH_FIELDS[name]?.let { input?.field(it)?.text() }
    val command = input?.field("command")?.text().orEmpty()
    return when {
        tool != null -> listOf(tool)
        edited != null -> checkEditedFile(path = edited, directory = payload.field("cwd")?.text())?.let(::listOf)
        command.all { it.isUnicodeWhiteSpace() } -> null
        else -> checkNamedConfiguration(command = command)?.let(::listOf) ?: checkCommand(command, 0)
    }
}
