# 0023. Gitmoji commit messages and pull request titles

Date: 2026-11-28

## Context

We want the type of each change to be recognisable at a glance in the history and in pull request titles.

## Decision

Follow [gitmoji](https://gitmoji.dev). Each commit message and pull request title starts with the relevant gitmoji as a Unicode character, followed by an imperative summary in sentence case with no full stop, for example `✨ Add street detector confidence window`.

## Alternatives considered

- **Conventional Commits (`feat:`, `fix:` and so on).** Machine-readable, but we don't generate changelogs or versions from commits, and gitmoji is quicker to scan.

## Consequences

- The type of change is visible at a glance on `main`, through squash-merged pull request titles ([0021](0021-pull-requests-and-squash-merge.md)), and on branches.
- Contributors need the gitmoji list to hand. Tooling such as `gitmoji-cli` or a commit-msg hook could enforce it later if needed.
