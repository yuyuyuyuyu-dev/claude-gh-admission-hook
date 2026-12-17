package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

import dev.yuyuyuyuyu.claudeghadmissionhook.respond
import dev.yuyuyuyuyu.claudeghadmissionhook.spec.Sandbox
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class Outcome(
    val decision: String?,
    val reason: String,
)

fun Sandbox.respondTo(
    payload: String,
    directory: String = root,
): Outcome {
    val given = Json.parseToJsonElement(payload).jsonObject
    val located = if ("cwd" in given) given else JsonObject(given + ("cwd" to JsonPrimitive(directory)))
    val output = respond(input = located.toString().encodeToByteArray()) ?: return Outcome(decision = null, reason = "")
    val decision =
        Json
            .parseToJsonElement(output)
            .jsonObject
            .getValue("hookSpecificOutput")
            .jsonObject
    return Outcome(
        decision = decision.getValue("permissionDecision").jsonPrimitive.content,
        reason = decision.getValue("permissionDecisionReason").jsonPrimitive.content,
    )
}
