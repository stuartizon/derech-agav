# 0032. Download every recording before the first walk

Date: 2026-12-12

Supersedes [0009](0009-download-the-whole-citys-audio.md).

Superseded in part by [0033](0033-keep-stories-in-their-own-file-found-by-street-id.md), for the list of recordings to download.

## Context

Every story is recorded in advance ([0024](0024-narrate-with-gemini-tts-names-in-pointed-hebrew.md)). With all 1,819 stories recorded, the recordings come to about 800 MB, far too much to bundle in the app, which is how test builds have carried them so far. Fetching each story's recording as it starts would tell a server which street the user is on, and would need signal mid-walk. A download of the stories near the user would need their location, which the app doesn't have at first open.

## Decision

- **Download every recording, once, after onboarding.** Get started starts it. It downloads only on Wi-Fi (or another connection that isn't metered) and waits for one otherwise. It runs in the background with Android's WorkManager, so it carries on when the app closes, and it keeps what it has when interrupted, carrying on from there next time.
- **What to download** is the list of recordings that comes with the app (`pipeline/data/processed/recordings.json`), each with its URL on R2 and SHA-256. Each file is checked against its hash and named by it.
- **No walks until it's done.** Until every recording has downloaded once, a card where Start a walk will be says how it's getting on: downloading with a percentage, waiting for Wi-Fi, or offline. There's no streaming and no starting a walk with text to speech instead.
- **Later additions download quietly.** Once the first download is complete it stays complete: recordings a newer app adds download in the background without the card, and a story whose recording hasn't arrived yet doesn't play until it has: its street is treated as one with no story. Stories only ever play from their recordings, never with the phone's own text to speech.
- The recordings can't be deleted from inside the app, since it needs them. If Android's Clear storage removes them, the download starts again.

## Alternatives considered

- **Stream each story as it starts.** Small to install and nothing to set up, but needs signal mid-walk, can start late, and tells the server where the user is.
- **Bundle a starter set and download the rest by neighbourhood.** Location isn't granted at first open, so it would download streets nowhere near the user.
- **Let people walk straight away, streaming or reading with text to speech until the download finishes** ([0009](0009-download-the-whole-citys-audio.md)). Means two ways of playing every story and a first walk that sounds worse; on Wi-Fi the wait is a few minutes.

## Consequences

- The APK no longer carries recordings, so it stays small however many stories are recorded.
- The first walk waits for the download: a few minutes on Wi-Fi, longer for someone who waits for Wi-Fi.
- Downloads reveal nothing about where the user is: every recording downloads, in the list's order.
- Choosing mobile data, onboarding's line about the download and a progress notification follow as their own changes. Updating recordings and text without a new app needs a list on R2 that the app checks, in place of the bundled one.
