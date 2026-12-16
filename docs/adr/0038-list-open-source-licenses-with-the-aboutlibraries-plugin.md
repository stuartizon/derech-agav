# 0038. List the open-source licenses with the AboutLibraries Gradle plugin

Date: 2026-12-15

## Context

The app ships other people's code, and their licenses ask for credit wherever it's shipped. MapLibre Android is BSD 2-clause, which asks for its copyright notice in "the documentation and/or other materials" of a binary. Its native map engine bundles C++ libraries, such as RapidJSON, Boost and earcut, each with its own notice. AndroidX, Compose, Media3, WorkManager, DataStore and Kotlin are Apache 2.0, which asks for a copy of the license. Apps usually do this with an open-source licenses screen. The list has to stay right as dependencies change, and test-only libraries aren't shipped, so they don't belong on it.

## Decision

The [AboutLibraries](https://github.com/mikepenz/AboutLibraries) Gradle plugin (`com.mikepenz.aboutlibraries.plugin.android`, Apache 2.0) writes the list at build time from each variant's runtime dependencies and their Maven metadata, into `res/raw/aboutlibraries.json`. About's Open source card has a **Licenses** row that opens our own screen of it: each library's name, version and license in About's white card, with its license in full on a page of its own when tapped.

- The plugin runs in **offline mode**, so builds don't depend on the network. Offline it knows each license by name only, so `app/aboutlibraries/` supplies the texts: Apache 2.0 from apache.org, and MapLibre's own license files, with their copyrights filled in. MapLibre Android's is its `platform/android/LICENSE.md` at the tag of the version the app uses, which includes the notices of the libraries inside its native engine. When MapLibre is updated, copy that file again. It also adds the Rubik font, which isn't a dependency, with its SIL Open Font License, so the font is credited there rather than in About's Credits.
- A unit test fails if any shipped library has no license text, so a new dependency under a new license is caught in CI.
- Only the plugin is used, not AboutLibraries' runtime libraries. They are compiled for Java 21, and our unit tests run on JDK 17.

## Alternatives considered

- **Google's OSS Licenses plugin.** Its screen needs Google Play services, which the app doesn't use.
- **A hand-written list.** It goes out of date each time a dependency changes.
- **AboutLibraries' ready-made Compose screen.** It would mean moving the app and CI to JDK 21, and it looks different from About.

## Consequences

- New dependencies appear on the screen by themselves. One under a license that isn't in `app/aboutlibraries/licenses/` fails the test until its text is added.
- MapLibre's license file has to be copied again when MapLibre is updated.
