package dev.yuyuyuyuyu.claudeghadmissionhook

fun reRunWorkflowRun(arguments: Arguments): Verdict =
    Verdict.Writes(
        Write.RE_RUN_WORKFLOW_RUN,
        Verdict.AskIfAccessible(
            repository = arguments.namedRepository(),
            command = "gh run rerun",
            hint = arguments.repositoryInFull(),
            then =
                listOf(
                    Verdict.Exempted(Write.RE_RUN_WORKFLOW_RUN, "`gh run rerun` would re-run a workflow run."),
                ),
        ),
    )
