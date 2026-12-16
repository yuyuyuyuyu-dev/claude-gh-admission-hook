package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

fun permissionDecisionIn(output: String?): String? =
    output?.let {
        Json
            .parseToJsonElement(it)
            .jsonObject
            .getValue("hookSpecificOutput")
            .jsonObject
            .getValue("permissionDecision")
            .jsonPrimitive
            .content
    }

val DECISION_FOR_EACH_LIST = mapOf("allow" to null, "ask" to "ask", "deny" to "deny")
