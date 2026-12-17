package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.test.fail

fun bashPayload(command: String) =
    buildJsonObject {
        put("tool_name", JsonPrimitive("Bash"))
        putJsonObject("tool_input") { put("command", JsonPrimitive(command)) }
    }.toString()

fun commandIn(
    reason: String,
    introduction: String,
): String =
    Regex("""$introduction `([^`]*)`""").find(reason)?.groupValues?.get(1)
        ?: fail(message = "No command follows \"$introduction\" in: $reason")

fun editPayload(
    tool: String,
    field: String,
    path: String,
    directory: String? = null,
) = buildJsonObject {
    put("tool_name", JsonPrimitive(tool))
    putJsonObject("tool_input") { put(field, JsonPrimitive(path)) }
    put("cwd", JsonPrimitive(directory))
}.toString()
