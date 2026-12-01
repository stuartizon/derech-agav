# Derech Agav · דרך אגב

*By the way: the stories behind Tel Aviv's street names.*

An Android app that works out which street you're walking down and tells you about the person it's named after, as audio, text and an illustrated portrait. Walk a street to unlock its full story, colour it in on the map and add its namesake to your collection.

It covers Tel Aviv only, and is likely to stay that way.

## Status

Early days. The app shows its onboarding screen, then the offline map of Tel Aviv with a dot for where you are and the name of the street you're walking on. As soon as it knows the street, the street guide's English entry for its namesake plays with the phone's own text to speech, in a mini player over the map, as if a walk had started by itself. The first milestone is a throwaway test app with a MapLibre map of Tel Aviv, live street detection on real walks, and on-phone speech reading a few hand-written stories.

## Running the app

The app is in `app/`, a Gradle project (Kotlin, Jetpack Compose). It needs Android 10 or later.

**Without installing anything:** every build of `main` that touches `app/` replaces `derech-agav-debug.apk` on the [Latest debug build](https://github.com/stuartizon/derech-agav/releases/tag/latest) pre-release. Open that page on your phone and tap the APK to install it. The first time, Android asks you to allow installing apps from your browser. Builds are all signed with the same debug key in `app/debug.keystore`, so each one installs over the last.

To try a pull request before it merges, open the **App** workflow run from its checks and download the `derech-agav-debug-apk` artifact, which is a zip of the APK.

**Without a phone at all:** screenshots of each screen are committed in `app/src/test/screenshots/`, so a pull request that changes a screen shows the old and new screenshots under **Files changed** ([ADR 0022](docs/adr/0022-commit-screenshots-of-the-screens.md)). The screens are drawn by Robolectric, so the map is a plain stand-in.

**With the Android SDK** (Android Studio, or the command-line tools and JDK 17), from the root of the repo:

```sh
./go app-build       # build the debug APK
./go app-check       # build, run Android lint and the unit tests (Robolectric, no device needed), checking the screenshots, as CI does
./go app-install     # install on a phone connected with USB debugging
./go app-screenshots # record screenshots of the screens into app/src/test/screenshots/
```

These run Gradle in `app/`, so `./gradlew` works there too.

When you change a screen, run `./go app-screenshots` and commit the new images. `./go app-check` fails if a screen no longer matches its screenshot, and writes before, difference and after images to `app/build/outputs/roborazzi/`.

### Trying stories without walking

In debug builds, long-press a street on the map to play its story at once, as if you'd just walked onto it. The phone buzzes when a story starts. It picks the nearest street with a story within about a finger's width, so zoom in to pick between streets close together. Release builds ignore long-presses for now; once the app remembers the streets you've walked, they may let you replay those.

### Recording a test walk

Debug builds have a second launcher icon, **Walk recorder**, for recording real walks as GPS tracks to test street detection against ([ADR 0021](docs/adr/0021-record-test-walks-as-gpx-in-debug-builds.md)). Release builds don't include it.

1. Open **Walk recorder** and tap **Start recording**. The first time, allow precise location and notifications.
2. Lock the phone and walk. A "Recording a walk" notification stays up, with a GPS fix saved every second.
3. Tap **Stop** on the notification, or **Stop recording** in the recorder.
4. Tap **Share** next to the walk to send its GPX file to Drive, Gmail, Quick Share or similar. Drop it on [gpx.studio](https://gpx.studio) to check it on a map.

Walks stay in the app's private storage until shared, and go if the app is uninstalled or its storage cleared.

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
