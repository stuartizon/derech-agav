# Contributing

## Issues

The backlog lives in [GitHub issues](https://github.com/stuartizon/derech-agav/issues) ([ADR 0022](docs/adr/0022-github-issues-for-work-tracking.md)). Every user story, task, bug or chore is an issue before work starts. Larger pieces of work get a tracking issue with a checklist of sub-issues. Each issue says what's in scope, how we'll know it's done, and what it depends on.

## Test-first

Work is test-first by default, using red, green, refactor ([ADR 0020](docs/adr/0020-test-driven-development.md)):

1. **Red**: write a failing test that describes the behaviour, run it, and see it fail for the expected reason. Commit the failing test on its own.
2. **Green**: write the simplest implementation that makes it pass. Commit.
3. **Refactor**: tidy the code and tests with everything green. Commit.

Changes with no testable behaviour, such as pure visual styling, docs and ADRs, or reviewed story text, may skip the test. Say why in the pull request, with before and after screenshots for visual changes.

## Branches and pull requests

- Nothing is committed directly to `main`. Every change goes through a pull request ([ADR 0021](docs/adr/0021-pull-requests-and-squash-merge.md)).
- Branch from `main` with a short descriptive name that says what the change is, such as `street-detector`. Don't name branches after issue numbers.
- Commit little and often, one small, coherent step per commit.
- Pull requests are squash merged, so the title becomes the commit on `main` and follows the commit style below. The description says what changed, why, how it was tested, and `Closes #<issue>`.
- Keep pull requests small enough to review in one sitting. Split large issues into several.
- CI must pass. The app and the pipeline each have their own checks, which run only when their folders or `schema/` change.
- Update the README, this file and the ADRs in the same pull request as the change they describe.

## Commit messages

We use [gitmoji](https://gitmoji.dev) ([ADR 0023](docs/adr/0023-gitmoji-commit-messages.md)). Commit messages and pull request titles start with the emoji as a Unicode character, then an imperative summary in sentence case with no full stop:

```
✨ Add street detector confidence window
```

A failing test committed on its own uses ✅, for example `✅ Add failing test for corner GPS jitter`.

## Content changes

Story text, audio and portraits are reviewed in pull requests like code ([ADR 0019](docs/adr/0019-build-and-publish-content-in-ci.md)). Read the text diffs, listen to new or changed audio, and check new portraits before merging. Merging to `main` publishes.

## Architecture decision records

Significant decisions are recorded in [docs/adr/](docs/adr/README.md), one Markdown file each, numbered in sequence and copied from the template. Add one when choosing or changing a framework, library, service, data format or way of working, and list it in the index. Records aren't rewritten once adopted: a changed decision gets a new record that supersedes the old one, with "Supersedes" and "Superseded by" lines on both, and the old one is marked as superseded in the index.
