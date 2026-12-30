# 0054. Run story updates in the foreground when Android allows it

Date: 2026-12-30

Supersedes in part [0035](0035-download-the-stories-from-the-manifest.md), for updates running as plain background work.

## Context

The first download runs in the foreground, with a notification that stays up. Updates ran as plain background work, since they're small and Android doesn't let work started in the background go into the foreground.

But an update can be large: moving the recordings to Opus ([0053](0053-play-the-recordings-in-opus.md)) was about 270 MB. On a Samsung S24 with Android 17, Android stopped updates as soon as the user left the app, with the stop reason "background restriction", though the app wasn't restricted. They carried on only once the app was open again. The same update run in the foreground kept going.

## Decision

- **Every download asks to run in the foreground**, updates too, with the "Updating stories" notification they already had.
- **An update that can't, downloads quietly as before.** Android refuses when the app is in the background, as when the daily check finds the update. The update asks again as it goes, so it goes into the foreground if the user opens the app meanwhile.

## Consequences

- An update that starts, or carries on, while the app is open keeps downloading after the user leaves the app.
- An update found by the daily check can still be stopped until the app is next open.
