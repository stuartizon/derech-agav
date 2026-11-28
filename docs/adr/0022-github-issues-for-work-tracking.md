# 0022. Track all work in GitHub issues

Date: 2026-11-28

## Context

Work needs to be visible and plannable, and should be possible to pick up, by a person or an AI agent, without relying on chat history that may be lost.

## Decision

The backlog lives in GitHub issues in this repository. Every user story, task, bug and chore is an issue before work starts. Larger efforts get a tracking issue with a checklist of sub-issues. Issues say what's in scope, how we'll know it's done, and which other issues they depend on. Pull requests link their issue.

## Consequences

- The issue tracker is the single source of truth for planned and in-progress work.
- Ideas deferred from v1 (search, themed walks, "on this day", Hebrew, iOS, AR) can be issues too, labelled as later rather than lost in chat.
- There's a little overhead for very small changes, which is acceptable.
