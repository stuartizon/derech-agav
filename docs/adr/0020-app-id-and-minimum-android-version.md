# 0020. App ID `com.derechagav`, minimum Android 10

Date: 2026-11-28

Superseded by [0021](0021-compile-against-the-latest-android-sdk.md).

## Context

The Android app ([0003](0003-android-first-in-kotlin-and-compose.md)) needs an application ID, which can never change once the app is on Google Play, and a minimum Android version, which decides which phones can install it and which platform behaviour the code can rely on. The project's domain is `derechagav.com`.

## Decision

- Application ID and Kotlin package: **`com.derechagav`**, the domain reversed.
- Minimum version: **Android 10 (API 29)**.
- Target and compile version: the latest API level Google Play requires, currently 36. Raise it as Play's requirement moves.

## Alternatives considered

- **`com.derechagav.app`.** The suffix is only useful when one domain hosts several apps.
- **A lower minimum, such as Android 8 (API 26).** Reaches a few more old phones, but Android 10 is where foreground services gained the `location` type and "while using the app" location took its current form ([0011](0011-location-only-while-using-the-app.md)). Going lower means extra code paths for older location and storage behaviour, for very few users.

## Consequences

- The domain should be registered before the app is published, so the ID matches a domain we own.
- Location, foreground service and notification code can assume Android 10 or later.
