# 0036. Ask for notifications with a banner on the map

Date: 2026-12-15

Supersedes in part [0011](0011-location-only-while-using-the-app.md), for when notification permission is asked for.

## Context

On Android 13 and later, an app's notifications only show once the user has allowed them. The app used to ask with Android's own prompt as the first walk started. By then the first story download, which starts at Get started and shows its progress in a notification, has usually finished, and story updates download quietly in the background with nothing on the map. So the download's notification was never seen, and updates would have nowhere to show either.

Notifications are optional: a walk's media notification and lock screen controls show without the permission, and the app works without them.

## Decision

- Ask for notifications in context, with a banner on the map laid out like the location banner, the same size, rather than as a walk starts. Starting a walk no longer asks.
- Show it only once location is allowed, in the location banner's place, so there's only ever one banner.
- Its words cover everything notifications are for: a walk in progress, and the stories downloading or updating. They don't promise lock screen controls, which work without the permission.
- **Allow** opens Android's prompt. An **×** after it, read out as "Not now", dismisses it, unlike the location banner, since notifications are optional.
- It stops showing once notifications are allowed, or once it's been answered, by the × or Android's prompt, whatever the answer. After that, notifications can be turned on from the Permissions row in About. The answer is kept in the app's preferences, on the phone.
- Android 12 and earlier allow notifications without asking, so there's no banner.

## Alternatives considered

- **Asking as Get started is tapped, with Android's prompt straight away.** It would ask before location, and before the user has seen why, two system prompts in a row.
- **Asking only once an update is waiting.** Updates are found in the background, when there's nothing on screen to ask from.
- **Keeping the walk's prompt and not asking for the downloads.** The download and updates are what most need a notification, since they happen out of sight.

## Consequences

- A fresh install sees the first download's progress notification if they allow it straight after location.
- Someone who taps the × isn't asked again, so they won't see story update notifications unless they turn notifications on in the phone's settings.
