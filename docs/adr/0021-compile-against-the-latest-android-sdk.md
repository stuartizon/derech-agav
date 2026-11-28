# 0021. App ID `com.derechagav`, minimum Android 10, compile against the latest SDK

Date: 2026-11-28

Supersedes [0020](0020-app-id-and-minimum-android-version.md).

## Context

[0020](0020-app-id-and-minimum-android-version.md) set the app ID and minimum version, and tied the compile version to the target version Google Play requires. Current AndroidX libraries, such as Compose Foundation 1.13 and Material 3 1.5, won't build unless the app compiles against a newer API level than Play requires (API 37.1 or later in November 2026), so keeping the two equal means staying on old libraries.

The compile version only decides which platform APIs the code can call. It doesn't change how the app behaves at runtime, which the target version controls, or which phones can install it, which the minimum version controls.

## Decision

- Application ID and Kotlin package: **`com.derechagav`**, the domain reversed.
- Minimum version: **Android 10 (API 29)**.
- Target version: the latest API level Google Play requires, currently 36. Raise it as Play's requirement moves.
- Compile version: the latest stable API level, currently **37.2**, so we can stay on current AndroidX libraries. Raise it when the libraries need it.

## Alternatives considered

- **Keep compiling against the Play target (36).** Means holding Compose and other AndroidX libraries at versions that are falling out of date.
- **`com.derechagav.app`.** The suffix is only useful when one domain hosts several apps.
- **A lower minimum, such as Android 8 (API 26).** Reaches a few more old phones, but Android 10 is where foreground services gained the `location` type and "while using the app" location took its current form ([0011](0011-location-only-while-using-the-app.md)). Going lower means extra code paths for older location and storage behaviour, for very few users.

## Consequences

- The domain should be registered before the app is published, so the ID matches a domain we own.
- Location, foreground service and notification code can assume Android 10 or later.
- Code that calls APIs newer than the minimum version needs a version check, which Android lint flags. Compiling against a newer SDK makes more such APIs visible, so this matters a little more.
- Lint warns that the target version isn't the latest (`OldTargetApi`). That's expected while Play requires 36.
