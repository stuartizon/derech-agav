# 0019. Build and publish content in CI

Date: 2026-11-28

## Context

The content pipeline ([0013](0013-build-the-content-pipeline-in-python.md)) has two kinds of step:

- **Deterministic and cheap:** match entries to OpenStreetMap, assemble the content JSON, check it against the schema, and upload to R2.
- **Expensive and reviewed by a human:** translate and write stories, generate audio ([0008](0008-narrate-with-pre-generated-cloud-tts.md)) and generate portraits ([0017](0017-ai-portraits-from-photos-where-possible.md)). Each costs money per run, and its output must be approved before it's published.

Publishing from a laptop depends on whatever happens to be installed and checked out there, and needs service API keys on that machine.

## Decision

- The pipeline runs in **GitHub Actions**, not on a developer machine. Service API keys are stored as GitHub Actions secrets.
- **Generation runs on demand, only for what changed.** Each output is keyed by a hash of its inputs (source text, prompt, voice and settings), and unchanged items are skipped.
- **Generated text is committed to the repo** as reviewed source.
- **The street guide is parsed by hand and committed** (`pipeline/sources/raw/street-guide.json`), rather than fetched and parsed in CI. It's a 2005 book that rarely changes, so the steps after it work from a fixed, reviewable copy, and CI doesn't depend on Wikisource. Its English translation is made by hand too, and committed ([0023](0023-translate-the-street-guide-with-claude.md)).
- **Generated audio and portraits are uploaded to R2.** A lock file in the repo records each file's input hash and output hash.
- Content changes go through a pull request:
  1. A pull request adds or changes content.
  2. CI generates just the changed items and attaches them to the pull request for review: text as diffs, links to the new audio and portraits.
  3. A person reviews the text, listens to the audio and checks the portraits, then merges.
  4. On merge to `main`, CI assembles the content, checks it against the schema, uploads to R2 and updates the manifest ([0016](0016-publish-content-as-versioned-json.md)).

## Alternatives considered

- **Run the whole pipeline on a laptop.** Simpler at first, but publishing isn't reproducible and API keys live on a personal machine.
- **Regenerate everything on every CI build.** Costs money on every run and could silently change stories and portraits that were already approved.

## Consequences

- Publishing is reproducible and happens from one place.
- Reviewing content works like reviewing code, through pull request diffs.
- The pipeline needs caching by input hash, and a lock file kept in step with R2.
- Audio and portraits need a place to be reviewed before merge, for example uploaded to a staging prefix on R2.
- The pipeline can still be run locally while developing, but only CI publishes.
