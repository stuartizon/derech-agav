# 0002. Keep the app, content pipeline and shared schema in one repo

Date: 2026-11-28

## Context

The project has two codebases in different languages: the Android app ([0003](0003-android-first-in-kotlin-and-compose.md)) and an offline content pipeline that builds what the app reads ([0013](0013-build-the-content-pipeline-in-python.md)). They are tightly coupled through one contract: the content database and its manifest ([0016](0016-publish-content-as-one-versioned-sqlite-database.md)). One person works on both.

## Decision

Use a single repository:

```
derech-agav/
├── app/                 # Android app (Kotlin, Compose, Gradle)
├── pipeline/            # content pipeline (Python)
│   ├── sources/         # guide extracts, manual fixes, pronunciation lexicon
│   └── out/             # build output (git-ignored), uploaded to R2
├── schema/              # shared contract: content DB layout + manifest format
├── map-style/           # MapLibre style JSON
├── docs/
└── .github/workflows/   # app and pipeline CI, each path-filtered
```

- `schema/` is the source of truth for the contract. Types on each side are generated from it, or checked against it, so a breaking change fails the build.
- Generated assets (audio, portraits, map tiles, the built database) are never committed. They are published to R2 ([0012](0012-host-content-on-cloudflare-r2.md)).
- Each side has its own CI workflow, triggered only by changes to its own folders and `schema/`.

## Alternatives considered

- **Separate repos for the app and the pipeline.** Separate teams, permissions or release cadences would justify it, but there's one person, and releases are already separate (the app through the Play Store, content through R2). Splitting would let the two sides of the contract drift apart.

## Consequences

- A change to the content database lands on both sides in one commit.
- Docs, decisions and the map style live next to the code that depends on them.
- CI needs path filters so a pipeline change doesn't trigger an Android build.
