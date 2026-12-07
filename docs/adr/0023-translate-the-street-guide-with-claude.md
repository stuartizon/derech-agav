# 0023. Translate the street guide with Claude, by hand

Date: 2026-11-30

## Context

The street guide is in Hebrew ([0018](0018-content-sources-and-credits.md)) and v1 is in English ([0014](0014-english-only-in-v1-built-for-hebrew.md)). The stories need a faithful English version of each entry to start from. The guide has about 1,900 entries, around 360 Hebrew characters each, and it rarely changes, so translating it is close to a one-off job.

## Decision

- **Claude translates the guide, one entry at a time,** with a fixed prompt asking for a faithful translation into American English, the app's English ([product.md](../product.md#copy-rules)): every fact kept and nothing added, names spelled as English writers usually spell them.
- **It's run by hand** with `./go translate-street-guide`, like parsing the guide, and not in CI. The English goes in its own committed file, `pipeline/sources/processed/street-guide.en.json`, and is reviewed in a pull request.
- **Each translation is keyed by a hash of its inputs** (the Hebrew entry, the prompt and the model), as [0019](0019-build-and-publish-content-in-ci.md) describes. A run only translates entries whose hash is new, and drops translations of entries that are no longer in the guide.
- Retelling entries as short spoken stories is a separate, later step that starts from this translation.

## Consequences

- Translating the whole guide costs roughly $10. Re-runs after a few entries change cost cents.
- Whoever runs it needs `ANTHROPIC_API_KEY` set. `docker compose` passes it through to the pipeline container.
- Changing the prompt or the model changes every hash, so the next run translates everything again.
- The first run translates a sample of entries, so the quality can be judged before paying for the rest.
