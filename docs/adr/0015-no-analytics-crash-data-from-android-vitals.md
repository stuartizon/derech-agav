# 0015. No analytics; crash data from Android vitals only

Date: 2026-11-28

## Context

We'd like to know when the app crashes or freezes. But usage data from this app is sensitive: even "which stories were played" effectively reveals where someone walked.

## Decision

- No analytics in v1.
- Crash and freeze data comes only from the Play Console's **Android vitals**, which needs no code in the app.

## Alternatives considered

- **A crash reporter in the app.** Gives more detail than Android vitals. Deferred until needed. If one is added, it must never record location or story or street IDs.

## Consequences

- Nothing about users or their walks is collected, which keeps the privacy policy and the Play data-safety form simple.
- We learn little about how the app is used. Feedback has to come from users directly.
