# 0001. Record architecture decisions

Date: 2026-11-28

## Context

The app's design and technical choices were worked out in AI chat sessions whose transcripts may not last. When we pick up work later, or bring in someone new, we need to know why things are the way they are without relying on that history.

## Decision

Record significant decisions as architecture decision records (ADRs) in `docs/adr/`, one Markdown file per decision, named `NNNN-short-title.md` and following [`template.md`](template.md): Context, Decision, Alternatives considered, Consequences. This is Michael Nygard's format plus an explicit section for rejected alternatives.

- Past ADRs aren't rewritten. If a decision changes, a new ADR supersedes it and both are kept, with a "Supersedes" / "Superseded by" line under the date linking them. With no such line, a record is current.
- `README.md` in this directory is the index.

## Alternatives considered

- **One architecture document.** Harder to scan, and it hides when and why individual decisions changed.
- **Plain Nygard template.** It has no place for rejected alternatives, which are often as useful as the decision itself.

## Consequences

- There's a lightweight, reviewable record of why things are the way they are.
- Adding an ADR becomes part of the change for any significant decision.
