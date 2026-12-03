package dev.yuyuyuyuyu.claudeghadmissionhook.nonspec

const val GITHUB_THAT_DOES_NOT_ANSWER = """#!/bin/sh
exec sleep 60
"""

const val GITHUB_WHERE_ANOTHER_USER_OWNS_THE_REPOSITORY = """#!/bin/sh
case "${'$'}*" in
  "api --hostname github.com graphql "*" owner=owner -f name=repo --jq "*) echo "user owner" ;;
  *) echo "GraphQL: Could not resolve to a Repository." >&2; exit 1 ;;
esac
"""

const val GITHUB_WHERE_THE_USER_OWNS_THE_REPOSITORY = """#!/bin/sh
case "${'$'}*" in
  "api --hostname github.com graphql "*" owner=owner -f name=repo --jq "*) echo "owner owner" ;;
  *) echo "GraphQL: Could not resolve to a Repository." >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_CLOSED_DRAFT_PULL_REQUEST = """#!/bin/sh
case "${'$'}*" in
  "pr view "*github.com/owner/repo*" -- 5") echo "CLOSED true" ;;
  *) echo "GraphQL: Could not resolve to a PullRequest." >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_DRAFT_AND_A_PUBLISHED_RELEASE_UNDER_ONE_TAG = """#!/bin/sh
case "${'$'}*" in
  "release view "*github.com/owner/repo*v1.0.0*) echo true ;;
  "release view "*github.com/owner/repo*untagged-0123456789abcdef0123*) echo true ;;
  "api "*github.com*repos/owner/repo/releases/tags/v1.0.0*) printf 'HTTP/2.0 200 OK\n\nfalse\n' ;;
  "api "*github.com*repos/owner/repo/releases/tags/untagged-0123456789abcdef0123*) printf 'HTTP/2.0 200 OK\n\ntrue\n' ;;
  "api "*github.com*"repos/owner/repo/releases") echo https://github.com/owner/repo/releases/tag/untagged-0123456789abcdef0123 ;;
  "api "*) echo "HTTP/2.0 404 Not Found"; exit 1 ;;
  *) echo "release not found" >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_DRAFT_NAMED_UNTAGGED = """#!/bin/sh
case "${'$'}*" in
  "release view "*github.com/owner/repo*untagged-0123456789abcdef0123*) echo true ;;
  "api "*github.com*repos/owner/repo/releases/tags/untagged-0123456789abcdef0123*) printf 'HTTP/2.0 200 OK\n\ntrue\n' ;;
  "api "*) echo "HTTP/2.0 404 Not Found"; exit 1 ;;
  *) echo "release not found" >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_DRAFT_PULL_REQUEST = """#!/bin/sh
case "${'$'}*" in
  "pr view "*github.com/owner/repo*" -- 5") echo "OPEN true" ;;
  "api --hostname github.com graphql "*" owner=owner -f name=repo --jq "*) echo "owner owner" ;;
  *) echo "GraphQL: Could not resolve to a PullRequest." >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_DRAFT_PULL_REQUEST_IN_ANOTHER_USERS_REPOSITORY = """#!/bin/sh
case "${'$'}*" in
  "pr view "*github.com/owner/repo*" -- 5") echo "OPEN true" ;;
  "api --hostname github.com graphql "*" owner=owner -f name=repo --jq "*) echo "user owner" ;;
  *) echo "GraphQL: Could not resolve to a PullRequest." >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_DRAFT_RELEASE = """#!/bin/sh
case "${'$'}*" in
  "release view "*github.com/owner/repo*v1.0.0*) echo true ;;
  "api "*) echo "HTTP/2.0 404 Not Found"; exit 1 ;;
  *) echo "release not found" >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_PUBLISHED_RELEASE = """#!/bin/sh
case "${'$'}*" in
  "release view "*github.com/owner/repo*v1.0.0*) echo false ;;
  *) echo "release not found" >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_PUBLISHED_RELEASE_AND_A_DRAFT_UNDER_ITS_TAG = """#!/bin/sh
case "${'$'}*" in
  "release view "*github.com/owner/repo*v1.0.0*) echo false ;;
  "release view "*github.com/owner/repo*untagged-0123456789abcdef0123*) echo true ;;
  "api "*github.com*repos/owner/repo/releases/tags/untagged-0123456789abcdef0123*) printf 'HTTP/2.0 200 OK\n\ntrue\n' ;;
  "api "*github.com*"repos/owner/repo/releases") echo https://github.com/owner/repo/releases/tag/untagged-0123456789abcdef0123 ;;
  "api "*) echo "HTTP/2.0 404 Not Found"; exit 1 ;;
  *) echo "release not found" >&2; exit 1 ;;
esac
"""

const val GITHUB_WITH_A_PULL_REQUEST_READY_FOR_REVIEW = """#!/bin/sh
case "${'$'}*" in
  "pr view "*github.com/owner/repo*" -- 5") echo "OPEN false" ;;
  *) echo "GraphQL: Could not resolve to a PullRequest." >&2; exit 1 ;;
esac
"""
