# App

The Android app, in Kotlin with Jetpack Compose. It needs Android 10 or later. What it does and how it looks is in [docs/product.md](../docs/product.md), and why it's built the way it is in the [ADRs](../docs/adr/README.md).

The app doesn't bundle the stories, recordings or pictures. It follows a small manifest on Cloudflare R2, which the [pipeline](../pipeline/README.md) publishes, and downloads them from there ([ADR 0035](../docs/adr/0035-download-the-stories-from-the-manifest.md)).

## Running the app

**Without installing anything:** every build of `main` that touches `app/` replaces `derech-agav-debug.apk` on the [Latest debug build](https://github.com/stuartizon/derech-agav/releases/tag/latest) pre-release. Open that page on your phone and tap the APK to install it. The first time, Android asks you to allow installing apps from your browser. Builds are all signed with the same debug key in `debug.keystore`, so each one installs over the last.

To try a pull request before it merges, open it in the GitHub app or your phone's browser and tap **Download the debug APK** in the comment the build posts. Each build of the pull request updates that comment and replaces the APK on a pre-release of its own, which is deleted when the pull request closes. Pull requests from forks don't get one; their APK is only in the **App** workflow run's `derech-agav-debug-apk` artifact.

**Without a phone at all:** screenshots of each screen are committed in `src/test/screenshots/`, so a pull request that changes a screen shows the old and new screenshots under **Files changed** ([ADR 0022](../docs/adr/0022-commit-screenshots-of-the-screens.md)). The screens are drawn by Robolectric, so the map is a plain stand-in.

**With the Android SDK** (Android Studio, or the command-line tools and JDK 17), from this folder:

```sh
./gradlew assembleDebug                                 # build the debug APK
./gradlew assembleDebug lintDebug verifyRoborazziDebug  # build, run Android lint and the unit tests (Robolectric, no device needed), checking the screenshots, as CI does
./gradlew installDebug                                  # install on a phone connected with USB debugging
./gradlew recordRoborazziDebug                          # record screenshots of the screens into src/test/screenshots/
```

When you change a screen, run `./gradlew recordRoborazziDebug` and commit the new images. `verifyRoborazziDebug` fails if a screen no longer matches its screenshot, and writes before, difference and after images to `build/outputs/roborazzi/`.

## Recording a test walk

Debug builds have a second launcher icon, **Walk recorder**, for recording real walks as GPS tracks to test street detection against ([ADR 0021](../docs/adr/0021-record-test-walks-as-gpx-in-debug-builds.md)). Release builds don't include it.

1. Open **Walk recorder** and tap **Start recording**. The first time, allow precise location and notifications.
2. Lock the phone and walk. A "Recording a walk" notification stays up, with a GPS fix saved every second.
3. Tap **Stop** on the notification, or **Stop recording** in the recorder.
4. Tap **Share** next to the walk to send its GPX file to Drive, Gmail, Quick Share or similar. Drop it on [gpx.studio](https://gpx.studio) to check it on a map.

Walks stay in the app's private storage until shared, and go if the app is uninstalled or its storage cleared.

