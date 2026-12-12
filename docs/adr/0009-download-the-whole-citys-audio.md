# 0009. Download the whole city's audio, falling back to on-phone speech

Date: 2026-11-28

Superseded by [0032](0032-download-every-recording-before-the-first-walk.md).

## Context

Narration is pre-generated audio ([0008](0008-narrate-with-pre-generated-cloud-tts.md)). For about 1,500 stories that's roughly 150–350 MB for Tel Aviv: too much to bundle in the app. Stories unlock on the street ([0007](0007-teaser-from-anywhere-full-story-on-the-street.md)), so fetching a story's audio at that moment would tell the server where the user is.

## Decision

- Download the **whole city's** audio as one bundle, in the background on Wi-Fi after first launch. The user can delete it.
- Until it has downloaded, stories are read with **on-phone text-to-speech**, so someone can walk straight away.

## Alternatives considered

- **Stream or fetch each story when needed.** Reveals the user's location to the server.
- **Download audio for the area around the user.** Same problem.
- **Let the user pick neighbourhoods to download.** Smaller downloads, but adds a choice most users don't want to make.
- **Google Play asset delivery.** Google hosts and delivers the audio with the app, with no hosting cost or location issue, but every audio change would need a new app release.

## Consequences

- Downloads reveal nothing about where the user is.
- The app needs a download manager with Wi-Fi-only, resumable downloads, plus a way to delete the audio.
- Two playback paths, files and on-phone speech, have to behave the same from the user's point of view.
