# 0046. Load story pictures with Coil

Date: 2026-12-22

## Context

My Tel Aviv shows every story you've heard in one long grid, up to 1,851 of them. Each picture is a 768 px square WebP on the phone, shown there in an 88 dp circle. Reading them on the main thread as they came into view, at full size, held up scrolling, and scrolling back read them again. Pictures need to be read in the background, at the size they're shown, with recent ones kept in memory.

## Decision

Story pictures in the app's screens are loaded with [Coil](https://github.com/coil-kt/coil) (`io.coil-kt.coil3:coil-compose`, Apache 2.0). Its `AsyncImage` does all three. Only the Compose library is used, not Coil's network libraries: the pictures are still downloaded with the recordings, by the app's own download.

While a picture loads its shape is plain light sea. If it can't be read, the story's initials show, as for a story with no picture.

## Alternatives considered

- **Our own background loading and cache.** Little code to start with, but we'd have to get cancelling, sizing and the cache's memory limit right ourselves.

## Consequences

- Pictures appear a moment after the screen the first time they're shown, instead of holding it up.
- Screenshot tests set Coil to read pictures at once, so they're in the screenshots.
- The lock screen and notification picture is a plain bitmap, not a Compose image, so it's still read directly.
