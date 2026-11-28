# 0003. Build for Android first, in Kotlin with Jetpack Compose

Date: 2026-11-28

## Context

Derech Agav is a phone app used while walking: it tracks location during a walk, plays audio with the screen off, and may later anchor content in the street with AR. The first target users are on Android, and an iPhone version is not needed up front.

## Decision

Build the app for Android only in v1, natively in Kotlin with Jetpack Compose for the UI.

## Alternatives considered

- **React Native with Expo.** Would save building twice if an iPhone version became likely soon, but background location, media sessions and AR are all harder outside native code.
- **Flutter.** Same trade-off as React Native, in a language that isn't already familiar.

## Consequences

- Background location with a foreground service, Media3 audio sessions and ARCore all use their first-class native APIs.
- An iPhone version would be a separate build. If one becomes likely, this decision should be revisited before then.
