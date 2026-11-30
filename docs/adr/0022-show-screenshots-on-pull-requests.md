# 0022. Show screenshots of the app on pull requests

Date: 2026-11-30

## Context

Reviewing a change to the app's screens meant downloading the APK from the pull request's checks and installing it on a phone. We want to see what a change looks like in the pull request itself.

The app's screens are Jetpack Compose, which can be drawn on the JVM. The map is MapLibre, which draws with OpenGL and needs a real Android device or emulator.

## Decision

We take screenshots two ways, and CI shows them on each pull request in one comment that it updates on every push.

- **The screens, with [Roborazzi](https://github.com/takahirom/roborazzi).** `ScreenshotsTest` in the app's unit tests draws each screen with Robolectric, on a Pixel 7 sized screen, with a plain stand-in for the map. On `main`, CI records them and keeps them in `main/` on the `screenshots` branch. On a pull request, CI compares the screens with those, and the comment shows a before, difference and after image for each changed screen, the new screens, and the names of the unchanged ones. `./go app-screenshots` and `./go app-compare-screenshots` do the same locally.
- **The map, from an Android emulator in CI**, which is the only way to see it drawn. This comes as a separate step.

The images a comment shows are pushed to `pr-<number>/<run>/` on the `screenshots` branch and linked by commit, because GitHub can't attach images to comments through its API. Pull requests from forks get no screenshots, since their token can't push or comment.

The screenshots are for looking at, not a gate: a visual change never fails the build.

## Alternatives considered

- **An emulator for everything.** One tool instead of two, and it draws the map. But it adds several minutes to every run, is prone to flaky boots and timing, gives noisy pixel differences, and needs each screen state driven through the app. Roborazzi takes seconds, gives exact differences, and sets up any state directly.
- **Paparazzi** for the JVM screenshots. Roborazzi runs on Robolectric, which the unit tests already use.
- **Appetize.io**, which runs the APK in a browser. Its free tier allows 30 minutes a month.

## Consequences

- New screens get a test in `ScreenshotsTest` so they show up on pull requests.
- The `screenshots` branch grows with every pull request that changes a screen. It holds only images and can be cleared out if it gets large; old comments then lose their images.
- Robolectric's drawing is close to a phone's but not identical, so check anything subtle, like shadows or text rendering, on a phone.
