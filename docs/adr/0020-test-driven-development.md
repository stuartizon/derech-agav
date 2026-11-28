# 0020. Test-driven development with red, green, refactor

Date: 2026-11-28

## Context

The project is starting from nothing: an Android app and a content pipeline ([0002](0002-one-monorepo.md)). Much of the work will be AI-assisted. The riskiest logic, such as street detection, unlocking, content validation and stable IDs, is easy to get subtly wrong and hard to check by hand on a walk.

## Decision

Work test-first by default, using the red-green-refactor cycle:

1. **Red**: write a failing test for the behaviour and commit it on its own, before any implementation.
2. **Green**: make it pass with the simplest implementation and commit.
3. **Refactor**: improve the code with the tests green and commit.

The failing-test commit lives on the feature branch. Squash merging ([0021](0021-pull-requests-and-squash-merge.md)) collapses it on `main`, but it stays visible in the pull request.

Changes with no testable behaviour may skip the test, with the reason given in the pull request. Examples are pure visual styling (with before and after screenshots), documentation and ADRs, and reviewed story text.

## Consequences

- Behaviour is covered by tests from the first line of code.
- Branches have more, smaller commits, which suits "commit little and often".
- Test tooling has to be set up first on each side: for example JUnit and Compose UI tests in `app/`, and `pytest` in `pipeline/`.
- Location-dependent behaviour needs to be testable without walking, for example by replaying recorded GPS tracks through the street detector.
