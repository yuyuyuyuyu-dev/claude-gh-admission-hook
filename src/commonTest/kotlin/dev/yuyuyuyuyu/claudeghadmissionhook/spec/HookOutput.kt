package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

fun permissionDecisionIn(output: String?): String? = fieldIn(output = output, name = "permissionDecision")

fun permissionDecisionReasonIn(output: String?): String? = fieldIn(output = output, name = "permissionDecisionReason")

private fun fieldIn(
    output: String?,
    name: String,
): String? =
    output?.let {
        Json
            .parseToJsonElement(it)
            .jsonObject
            .getValue("hookSpecificOutput")
            .jsonObject
            .getValue(name)
            .jsonPrimitive
            .content
    }
