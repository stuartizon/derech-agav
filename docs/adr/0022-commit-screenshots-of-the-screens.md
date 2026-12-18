# 0022. Commit screenshots of the app's screens, checked by the tests

Date: 2026-11-30

## Context

Reviewing a change to the app's screens meant downloading the APK from the pull request's checks and installing it on a phone. We want to see what a change looks like in the pull request itself.

The app's screens are Jetpack Compose, which can be drawn on the JVM. The map is MapLibre, which draws with OpenGL and needs a real Android device or emulator.

## Decision

We screenshot the app's screens with [Roborazzi](https://github.com/takahirom/roborazzi) and commit the images.

- `ScreenshotsTest`, in the app's unit tests, draws each screen with Robolectric on a Pixel 7 sized screen, with a plain stand-in for the map.
- The images live in `app/src/test/screenshots/`. `./gradlew recordRoborazziDebug` records them.
- `./gradlew verifyRoborazziDebug`, which CI runs, checks every screen against its image and fails if one no longer matches. On failure, CI's `reports` artifact has a before, difference and after image for each screen that changed.
- A pull request that changes a screen commits the new image with it, so GitHub's **Files changed** shows the old and new screenshots side by side.

The map isn't screenshotted for now.

## Alternatives considered

- **An emulator for everything.** One tool, and it draws the map. But it adds several minutes to every run, is prone to flaky boots and timing, gives noisy pixel differences, and needs each screen state driven through the app. Roborazzi takes seconds, gives exact images, and sets up any state directly.
- **CI comments with the screenshots,** comparing with `main`. This was built first, with the images kept on a separate `screenshots` branch, since GitHub's API can't attach images to comments. Committed images give the same before and after in the diff, with no extra branch or bot comments, and catch unintended changes.
- **Paparazzi** for the JVM screenshots. Roborazzi runs on Robolectric, which the unit tests already use.
- **Appetize.io**, which runs the APK in a browser. Its free tier allows 30 minutes a month.

## Consequences

- New screens get a test in `ScreenshotsTest`, and changing a screen means running `./gradlew recordRoborazziDebug` and committing the images. That needs the Android SDK.
- Unintended visual changes fail the build.
- The repo grows by the images, about 50 to 100 KB a screen each time one changes.
- Robolectric's drawing is close to a phone's but not identical, so check anything subtle, like shadows or text rendering, on a phone.
- The map can only be seen by installing the APK. Screenshotting it on an emulator in CI is a separate question.
