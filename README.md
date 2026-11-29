# Derech Agav · דרך אגב

*By the way: the stories behind Tel Aviv's street names.*

An Android app that works out which street you're walking down and tells you about the person it's named after, as audio, text and an illustrated portrait. Walk a street to unlock its full story, colour it in on the map and add its namesake to your collection.

It covers Tel Aviv only, and is likely to stay that way.

## Status

Early days. The app shows its onboarding screen and nothing else yet. The first milestone is a throwaway test app with a MapLibre map of Tel Aviv, live street detection on real walks, and on-phone speech reading a few hand-written stories.

## Running the app

The app is in `app/`, a Gradle project (Kotlin, Jetpack Compose). It needs Android 10 or later.

**Without installing anything:** every build of `main` that touches `app/` replaces `derech-agav-debug.apk` on the [Latest debug build](https://github.com/stuartizon/derech-agav/releases/tag/latest) pre-release. Open that page on your phone and tap the APK to install it. The first time, Android asks you to allow installing apps from your browser. Builds are all signed with the same debug key in `app/debug.keystore`, so each one installs over the last.

To try a pull request before it merges, open the **App** workflow run from its checks and download the `derech-agav-debug-apk` artifact, which is a zip of the APK.

**With the Android SDK** (Android Studio, or the command-line tools and JDK 17), from the root of the repo:

```sh
./go app-build       # build the debug APK
./go app-check       # build, run Android lint and the unit tests (Robolectric, no device needed), as CI does
./go app-install     # install on a phone connected with USB debugging
```

These download the map the app bundles, then run Gradle in `app/`. To build with `./gradlew` or Android Studio instead, run `./go download-map` first, and again whenever `app/map.properties` changes; the build stops and says so if the map is missing or out of date.

## Developer commands

`./go` at the root of the repo is a small bash script of shortcuts for everything: run it with no arguments to list them. The pipeline runs in Docker, so it needs [Docker](https://docs.docker.com/get-docker/); see [pipeline/README.md](pipeline/README.md). CI runs the same commands.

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
