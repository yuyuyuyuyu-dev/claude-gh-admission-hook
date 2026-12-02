# claude-gh-admission-hook

A hook that restricts how Claude Code reaches GitHub.

## Table of contents

- [Why it was made](#why-it-was-made)
- [What it does](#what-it-does)
- [How to use](#how-to-use)
- [License](#license)

## Why it was made

Claude Code now starts in auto mode by default, and I no longer expect to prevent every unintended change to my local files. So I decided to accept that risk locally, and to defend the remote side properly instead.

Online storage is not reachable from my command line, so it was never a problem for me. The only problem left was GitHub access through the `gh` command. That is why I wrote this hook.

## What it does

TODO

## How to use

### Requirements

- [kotlinstall](https://github.com/yuyuyuyuyu-dev/kotlinstall)

### Install the hook

```bash
kotlinstall install https://github.com/yuyuyuyuyu-dev/claude-gh-admission-hook.git
```

### Register the hook

After installing it, register it in `~/.claude/settings.json` as a `PreToolUse` hook. Asking Claude Code to do that is probably the easiest way, since it appears to carry documentation on the current structure of the file.

## License

[MIT](LICENSE)
