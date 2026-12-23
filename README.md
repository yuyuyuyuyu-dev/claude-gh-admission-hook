# claude-gh-admission-hook

A hook that restricts how Claude Code reaches GitHub.

## Table of contents

- [Why it was made](#why-it-was-made)
- [What it does](#what-it-does)
- [How to use](#how-to-use)
- [Development policy](#development-policy)
- [License](#license)

## Why it was made

Claude Code now starts in auto mode by default, and I no longer expect to prevent every unintended change to my local files. So I decided to accept that risk locally, and to defend the remote side properly instead.

Online storage is not reachable from my command line, so it was never a problem for me. The only problem left was GitHub access through the `gh` command. That is why I wrote this hook.

## What it does

By default, it keeps Claude Code's access to GitHub read-only. Writes, such as pushing a branch or creating a pull request, are denied unless you enable them.

### Enable writes

Choose what to let through in `~/.config/claude-gh-admission-hook/config.toml`, or under `$XDG_CONFIG_HOME` when it is set. For example:

```toml
[github.repository]
access = "own"

[github.repository.branch]
push-non-default = "allow"

[github.repository.pull-request]
create-draft = "ask"
```

- `allow` lets the write through, `ask` asks you first, and `deny` denies it.
- `access` limits writes to repositories you own (`own`) or can write to (`writable`), or sets no limit (`any`).

Unless you set it otherwise, the hook also asks you before Claude Code edits this file.

## How to use

### Requirements

- [kotlinstall](https://github.com/yuyuyuyuyu-dev/kotlinstall)

### Install the hook

```bash
kotlinstall install https://github.com/yuyuyuyuyu-dev/claude-gh-admission-hook.git
```

### Register the hook

After installing it, register it in `~/.claude/settings.json` as a `PreToolUse` hook. Asking Claude Code to do that is probably the easiest way, since it appears to carry documentation on the current structure of the file.

## Development policy

When in doubt, deny. If it is unclear whether a command writes to GitHub, the hook should deny it. This goes for everyone who works on this hook, AI coding agents included.

If the hook could judge every command correctly, there would be no doubt to settle. In practice, edge cases keep turning up, so I weighed the two mistakes it can make:

- **Denying a harmless command** is a bug, and fixing the bug is all it takes.
- **Letting a write through**, such as one that deletes a repository, may be impossible to undo.

I accept the first to avoid the second.

Access is read-only by default for the same reason. What I provide must not change without my knowing: if a user asked me about a feature added that way, I could not answer. It also follows the principle of least privilege.

## License

[MIT](LICENSE)
