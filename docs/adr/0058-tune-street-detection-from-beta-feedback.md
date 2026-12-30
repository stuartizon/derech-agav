# 0058. Tune street detection from beta testers' feedback, without a walk recorder

Date: 2026-12-30

Supersedes [0021](0021-record-test-walks-as-gpx-in-debug-builds.md).

## Context

Debug builds had a walk recorder, to save real walks as GPX tracks for street detection ([0005](0005-detect-the-current-street-on-the-phone.md)) to be tested against. Two walks were recorded and are replayed by the tests. What's left is fine-tuning, and that needs more people, phones and streets than one developer's recordings can cover.

## Decision

- Remove the walk recorder. Debug builds have the same screens, permissions and single launcher icon as release builds.
- Tune street detection from what beta testers on Google Play tell us, such as a story starting on the wrong street or too late after a turn.
- Keep the two recorded walks as tests. A change to street detection still has to replay both with no wrong streets.

## Consequences

- Testers describe a problem in words, as nothing records or sends where they walked ([0015](0015-no-analytics-crash-data-from-android-vitals.md)). A case they report has to be rebuilt by hand as a test.
- The recorder is in the git history if a new track is ever needed.
