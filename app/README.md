# App

The Android app, in Kotlin with Jetpack Compose. It needs Android 10 or later. What it does is in [docs/product.md](../docs/product.md), and how it looks in [docs/design.md](../docs/design.md).

The app doesn't bundle the stories, recordings or images. It follows a small manifest on Cloudflare R2, which the [pipeline](../pipeline/README.md) publishes, and downloads them from there.

## Running the app

**Without installing anything:** every build of `main` that touches `app/` replaces `derech-agav-debug.apk` on the [Latest debug build](https://github.com/stuartizon/derech-agav/releases/tag/latest) pre-release. Open that page on your phone and tap the APK to install it. The first time, Android asks you to allow installing apps from your browser. Builds are all signed with the same debug key in `debug.keystore`, so each one installs over the last.

Debug builds are an app of their own, "Derech Agav Debug", with the ID `com.derechagav.debug`, so one can be on your phone beside the app from Google Play. Each has its own walked streets and downloads its own stories.

To try a pull request before it merges, open it in the GitHub app or your phone's browser and tap **Download the debug APK** in the comment the build posts. Each build of the pull request updates that comment and replaces the APK on a pre-release of its own, which is deleted when the pull request closes. Pull requests from forks don't get one; their APK is only in the **App** workflow run's `derech-agav-debug-apk` artifact.

**Without a phone at all:** screenshots of each screen are committed in `src/test/screenshots/`, so a pull request that changes a screen shows the old and new screenshots under **Files changed**. The screens are drawn by Robolectric, so the map is a plain stand-in.

**With the Android SDK** (Android Studio, or the command-line tools and JDK 17), from this folder:

```sh
./gradlew assembleDebug                                 # build the debug APK
./gradlew assembleDebug lintDebug verifyRoborazziDebug  # build, run Android lint and the unit tests (Robolectric, no device needed), checking the screenshots, as CI does
./gradlew installDebug                                  # install on a phone connected with USB debugging
./gradlew recordRoborazziDebug                          # record screenshots of the screens into src/test/screenshots/
```

When you change a screen, run `./gradlew recordRoborazziDebug` and commit the new images. `verifyRoborazziDebug` fails if a screen no longer matches its screenshot, and writes before, difference and after images to `build/outputs/roborazzi/`.

## Version numbers

- **Version name:** two numbers, `versionName` in `build.gradle.kts`, raised by hand in a pull request. The beta is 0.9 and the first public release 1.0. After that, each release with something new for people raises the second number, and only a big change to the app raises the first. New stories and maps reach the app without a release, so they don't change it.
- **Build number:** `versionCode`, which people see as "build" in About. Google Play needs a higher one for each upload, so a release build takes it from the `BUILD_NUMBER` environment variable. Debug builds are all build 1, because Android won't install one over another with a higher number, so you can move between pull requests' builds.
- **Commit:** debug builds from CI show it after the version name, such as "Version 0.9-1f1bec0", and leave out the build number.

## Releasing to Google Play

1. In the Actions tab, run the **Release app** workflow on `main`. It runs the tests and builds a signed app bundle (`.aab`), which is what Google Play takes instead of an APK.
2. Download the bundle from the run's page and unzip it.
3. Upload it to a testing track or production in the [Play Console](https://play.google.com/console).

Google Play signs the app that people install with a key it keeps. We sign what we upload with an upload key of our own, which is in the repository's `UPLOAD_KEYSTORE_BASE64` and `UPLOAD_KEYSTORE_PASSWORD` secrets. If it's ever lost, Google Play can switch to a new one.

To make an upload key, with a JDK installed:

```sh
keytool -genkeypair -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Derech Agav"
base64 -i upload.jks | tr -d '\n'
```

The first command asks for a password. The second prints the file as text, for the `UPLOAD_KEYSTORE_BASE64` secret. Keep the file and its password somewhere safe, such as a password manager, and never commit them.
