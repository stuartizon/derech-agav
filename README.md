# Derech Agav · דרך אגב

*By the way: the stories behind Tel Aviv's street names.*

An Android app that works out which street you're walking down and tells you about the person it's named after, as audio, text and an illustrated portrait. Walk a street to unlock its full story, colour it in on the map and add its namesake to your collection.

It covers Tel Aviv only, and is likely to stay that way.

## Status

Early days. The first time it opens, the app shows its onboarding screen, then the offline map of Tel Aviv with a dot for where you are and a **My location** button in the top right corner to bring the map back to it. Once location is allowed, a banner in its place asks for notifications, with **Allow** and an **×** to say not now, and doesn't come back once answered ([ADR 0036](docs/adr/0036-ask-for-notifications-with-a-banner-on-the-map.md)). **Get started** also starts downloading the stories and every story's recording, on Wi-Fi ([ADR 0032](docs/adr/0032-download-every-recording-before-the-first-walk.md)). Their pictures download with them. They aren't in the app: it follows a small manifest on R2 to the current stories, so fixed stories and new takes arrive without a new app. Once it has them, it checks for newer ones on any connection each time it opens and once a day in the background, downloads their recordings quietly on Wi-Fi, without the card but with an "Updating stories" notification counting the new recordings that opens About when tapped, and switches to them as the next walk starts ([ADR 0035](docs/adr/0035-download-the-stories-from-the-manifest.md)). While the stories first download, a notification shows how far it's got and about how long is left. If it stops part way, opening the app carries it on. Until it's done, a card at the bottom of the map says how it's getting on, or that it's waiting for Wi-Fi or offline, where **Start a walk** will be. Waiting for Wi-Fi, **Use mobile data** asks first, then downloads them on mobile data instead, and updates from then on too, saved on the phone. The **Use mobile data** switch in About's settings shows that choice and changes it. Then tap **Start a walk**, lock the phone and walk: as you walk onto each street, the street guide's English entry for its namesake plays from its recording in a mini player over the map, with a real picture of who or what it's about where Wikimedia Commons has one (its initials otherwise), credited under it where its licence asks, and the street turns pink on the map. Streets you've walked stay pink after the app closes, saved on the phone only, unless you reset your progress in About's settings, which asks first and ends any walk. The full player opens as the walk starts, showing how long you've walked. Its **Previous** and **Next** go back and forward through the streets you've walked on this walk, even ones whose story was skipped because you'd already walked on. Swiping the mini player, or the full player's portrait, left and right does the same. The story and its controls show on the lock screen, where you can drag its progress bar to move the story, and go to the previous or next story, and earbud and headphone buttons play, pause and skip it. **End walk** at the bottom of the full player ends it. Stories play only on a walk. Beside My location, a **My Tel Aviv** button opens a screen that's only its title so far, with an ⓘ for **About**: the version, where the stories are up to, settings, credits, privacy and the open-source licenses. The first milestone is a throwaway test app with a MapLibre map of Tel Aviv, live street detection on real walks, and on-phone speech reading a few hand-written stories.

## Running the app

The app is in `app/`, a Gradle project (Kotlin, Jetpack Compose). It needs Android 10 or later.

**Without installing anything:** every build of `main` that touches `app/` replaces `derech-agav-debug.apk` on the [Latest debug build](https://github.com/stuartizon/derech-agav/releases/tag/latest) pre-release. Open that page on your phone and tap the APK to install it. The first time, Android asks you to allow installing apps from your browser. Builds are all signed with the same debug key in `app/debug.keystore`, so each one installs over the last.

To try a pull request before it merges, open it in the GitHub app or your phone's browser and tap **Download the debug APK** in the comment the build posts. Each build of the pull request updates that comment and replaces the APK on a pre-release of its own, which is deleted when the pull request closes. Pull requests from forks don't get one; their APK is only in the **App** workflow run's `derech-agav-debug-apk` artifact.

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
