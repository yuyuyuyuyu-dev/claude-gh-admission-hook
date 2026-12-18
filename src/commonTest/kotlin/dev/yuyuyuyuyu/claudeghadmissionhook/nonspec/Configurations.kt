package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

const val EVERY_WRITE_AS_IN_DOTFILES = """
[git]
pushToNonDefaultBranch = "allow"
forcePushToNonDefaultBranch = "ask"

[pr]
createDraft = "ask"
editDraft = "ask"

[release]
createDraft = "ask"
editDraft = "ask"
"""
