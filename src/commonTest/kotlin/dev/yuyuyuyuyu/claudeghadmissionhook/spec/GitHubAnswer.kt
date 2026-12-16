package dev.yuyuyuyuyu.claudeghadmissionhook.spec

import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.put

const val GITHUB_ANSWERS_FILE_NAME = "gh-answers.json"

class GitHubAnswer(
    val arguments: String,
    val output: String = "",
    val error: String = "",
    val exitCode: Int = 0,
    val delaySeconds: Int = 0,
)

fun answersInJson(answers: List<GitHubAnswer>): String =
    buildJsonArray {
        for (answer in answers) {
            addJsonObject {
                put("arguments", answer.arguments)
                put("output", answer.output)
                put("error", answer.error)
                put("exitCode", answer.exitCode)
                put("delaySeconds", answer.delaySeconds)
            }
        }
    }.toString()

const val GITHUB_STAND_IN = """#!/usr/bin/env python3
import fnmatch
import json
import os
import sys
import time

with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "$GITHUB_ANSWERS_FILE_NAME")) as file:
    answers = json.load(file)

arguments = " ".join(sys.argv[1:])
for answer in answers:
    if fnmatch.fnmatchcase(arguments, answer["arguments"]):
        time.sleep(answer["delaySeconds"])
        sys.stdout.write(answer["output"])
        sys.stderr.write(answer["error"])
        sys.exit(answer["exitCode"])

sys.stderr.write("The stand-in for gh has no answer for: " + arguments + "\n")
sys.exit(1)
"""
