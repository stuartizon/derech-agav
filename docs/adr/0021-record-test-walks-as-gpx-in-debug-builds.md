# 0021. Record test walks as GPX tracks, in debug builds only

Date: 2026-11-29

Superseded by [0058](0058-tune-street-detection-from-beta-feedback.md).

## Context

Street detection ([0005](0005-detect-the-current-street-on-the-phone.md)) will be built test-first by replaying recorded GPS tracks, so it can be tested without walking. The tracks have to be real walks in Tel Aviv, because the hard cases are what a phone's GPS really does at corners, on parallel streets and between tall buildings. That needs a way to record a walk on a phone, with the screen off, and get the file onto a computer.

Recording is a developer tool, not a feature. Location must never leave the phone without the user's say ([0015](0015-no-analytics-crash-data-from-android-vitals.md)), and the app asks only for "while using the app" location ([0011](0011-location-only-while-using-the-app.md)).

## Decision

- The recorder is in the app's **`debug` source set** (`app/src/debug/`), with its own "Walk recorder" launcher icon. Release builds don't contain its code, its permissions or its icon.
- It runs as a **foreground service** of type `location`, started from the recorder's screen, so it keeps recording with the screen off on "while using the app" location. It asks for a **GPS fix every second** straight from the phone's GPS (`LocationManager.GPS_PROVIDER`), not Google Play services' fused location, so the tracks show what the GPS really reports.
- Each walk is a **GPX 1.1** file, one track with one segment and a `trkpt` per fix, with latitude and longitude to 7 decimal places, `ele` and `time` (UTC, in milliseconds). Accuracy (metres), speed (m/s) and bearing (degrees), which GPX has no elements for, go in each point's `extensions` in the namespace `urn:derechagav:walk:1`. Values a fix doesn't have are left out.
- Points are written to the file as they arrive, so a crash loses at most the last fix.
- Files stay in the app's private storage until someone taps **Share**, which hands one file to another app through the Android share sheet.

## Alternatives considered

- **CSV.** Simpler to parse, but no map tool opens it without being told which column is which.
- **GeoJSON.** Opens in map tools, but has no standard place for each point's time.
- **A hidden button in the app itself.** Main code can't refer to anything in the debug source set, so it would mean shipping the recorder in release builds behind a flag.

## Consequences

- A walk opens straight away in any GPX viewer, such as gpx.studio, to check it before using it as a test track.
- Replaying needs a small GPX reader in the tests, which can ignore the extensions it doesn't need.
- Tracks recorded by people other than the developers would need a separate, user-facing decision about consent; this tool is only for us.
