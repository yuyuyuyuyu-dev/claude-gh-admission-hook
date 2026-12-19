package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

const val EVERY_WRITE_AS_IN_DOTFILES = """
[github.repository.branch]
push-non-default = "allow"
force-push-non-default = "ask"

[github.repository.pull-request]
create-draft = "ask"
edit-draft = "ask"

[github.repository.release]
create-draft = "ask"
edit-draft = "ask"
"""
