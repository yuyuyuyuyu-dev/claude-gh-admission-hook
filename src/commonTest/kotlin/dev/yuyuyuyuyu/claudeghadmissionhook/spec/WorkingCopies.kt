package dev.yuyuyuyuyu.claudeghadmissionhook.spec

fun Sandbox.workingCopyOnANonDefaultBranch(): WorkingCopy {
    val work = workingCopyWithAnOrigin()
    work.git("switch", "--quiet", "-c", "feature/x")
    work.write(path = "a", text = "a\n")
    work.git("add", "a")
    work.commit(message = "a")
    return work
}
