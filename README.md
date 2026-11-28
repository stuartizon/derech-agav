# Derech Agav · דרך אגב

*By the way: the stories behind Tel Aviv's street names.*

An Android app that works out which street you're walking down and tells you about the person it's named after, as audio, text and an illustrated portrait. Walk a street to unlock its full story, colour it in on the map and add its namesake to your collection.

It covers Tel Aviv only, and is likely to stay that way.

## Status

Early days. The app shows its onboarding screen and nothing else yet. The first milestone is a throwaway test app with a MapLibre map of Tel Aviv, live street detection on real walks, and on-phone speech reading a few hand-written stories.

## Running the app

The app is in `app/`, a Gradle project (Kotlin, Jetpack Compose). It needs Android 10 or later.

**Without installing anything:** every pull request that touches `app/` is built by the **App** workflow in GitHub Actions. Open the run from the pull request's checks, download the `derech-agav-debug-apk` artifact, unzip it, and open the APK on your phone. The first time, Android asks you to allow installing apps from that source.

**With the Android SDK** (Android Studio, or just the command-line tools and JDK 17), from `app/`:

```sh
./gradlew assembleDebug        # build the debug APK
./gradlew testDebugUnitTest    # run unit tests (Robolectric, no device needed)
./gradlew lintDebug            # run Android lint
./gradlew installDebug         # install on a phone connected with USB debugging
```

## Repo layout

| Folder | What |
| --- | --- |
| `app/` | Android app (Kotlin, Jetpack Compose) |
| `pipeline/` | Offline content pipeline (Python) |
| `schema/` | Shared contract: content JSON Schema and manifest format |
| `map-style/` | MapLibre style |
| `docs/product.md` | Product and design: screens, look, gamification, copy rules |
| `docs/adr/` | Architecture decision records |

See [docs/product.md](docs/product.md) for the screens, look and product decisions, [docs/adr](docs/adr/README.md) for why things are built the way they are, and [CONTRIBUTING.md](CONTRIBUTING.md) for how we work.

## Not in v1

Search · themed walks · "on this day" · Hebrew text and narration · iOS · AR.
