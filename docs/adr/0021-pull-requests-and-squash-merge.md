# 0021. All changes through pull requests, squash merged

Date: 2026-11-28

## Context

We want every change reviewed and checked before it lands, including AI-assisted work and content changes ([0019](0019-build-and-publish-content-in-ci.md)), and a readable history on `main`. The repo's first commit, the initial README and ADRs, went straight to `main` because an empty repo has no branch to open a pull request against.

## Decision

- Nothing is committed directly to `main`. Every change is made on a branch and merged through a pull request.
- Branches have **short descriptive names** that say what the change is, such as `street-detector` or `content-as-json`, **not issue numbers**.
- Commit little and often on the branch.
- Pull requests are **squash merged**, so each one becomes a single commit on `main`. The pull request title must therefore follow the commit convention ([0023](0023-gitmoji-commit-messages.md)).
- Pull request descriptions say what changed and why, how it was tested, and link the issue (`Closes #N`).

## Alternatives considered

- **Commit directly to `main`.** Fast for one person, but nothing is reviewed or checked before it lands.
- **Name branches after issue numbers.** Easy to generate, but a list of branches says nothing about what each one is. The issue is linked from the pull request instead.
- **Merge commits.** Keep every branch commit on `main`, including the red test-first commits, which makes the history noisy.
- **Rebase merging.** Keeps a linear history but still puts every small commit on `main`.

## Consequences

- `main` has one meaningful commit per change, and the detailed history stays in the pull request.
- Repository settings should enforce this: allow only squash merging, protect `main` (require pull requests and passing checks), and delete branches on merge.
