# 0020. App ID `com.derechagav`, minimum Android 10

Date: 2026-11-28

## Context

The Android app ([0003](0003-android-first-in-kotlin-and-compose.md)) needs an application ID, which can never change once the app is on Google Play, and a minimum Android version, which decides which phones can install it and which platform behaviour the code can rely on. The project's domain is `derechagav.com`.

## Decision

- Application ID and Kotlin package: **`com.derechagav`**, the domain reversed.
- Minimum version: **Android 10 (API 29)**.
- Target version: the latest API level Google Play requires, currently 36. Raise it as Play's requirement moves.
- Compile version: the latest stable API level, currently 37.2, because current AndroidX libraries such as Compose Foundation 1.13 won't build against anything older. The compile version only decides which platform APIs the code can see, so running ahead of the target doesn't change how the app behaves or which phones can install it.

## Alternatives considered

- **`com.derechagav.app`.** The suffix is only useful when one domain hosts several apps.
- **Compiling against the Play target (36).** Means holding Compose and other AndroidX libraries at versions that are falling out of date.
- **A lower minimum, such as Android 8 (API 26).** Reaches a few more old phones, but Android 10 is where foreground services gained the `location` type and "while using the app" location took its current form ([0011](0011-location-only-while-using-the-app.md)). Going lower means extra code paths for older location and storage behaviour, for very few users.

## Consequences

- The domain should be registered before the app is published, so the ID matches a domain we own.
- Location, foreground service and notification code can assume Android 10 or later.
- Calls to APIs newer than Android 10 need a version check. Android lint's `NewApi` check flags any that are missing.
- Lint warns that the target isn't the latest (`OldTargetApi`). That's expected while Play requires 36.

## Amended

On 2026-12-31 debug builds got an ID of their own, `com.derechagav.debug` ([#768](https://github.com/stuartizon/derech-agav/issues/768)). Google Play signs the app with another key than debug builds, so with one ID, neither could install over the other.
