# 0053. Play the recordings in Opus, and keep the MP3s

Date: 2026-12-29

## Context

The app downloads every recording and image before the first walk ([0032](0032-download-every-recording-before-the-first-walk.md)). At the end of December 2026 that was about 870 MB, 726 MB of it recordings: 25 hours of speech as 64 kbit/s mono MP3. That's a lot to ask of someone who wants to go for a walk ([#328](https://github.com/stuartizon/derech-agav/issues/328)).

The MP3s are the only copies of the takes we have. Gemini's own audio wasn't kept, and recording them again costs money.

## Decision

- **The app plays Opus at 24 kbit/s**, mono, in an Ogg file. That makes the recordings about 270 MB. Android has played it since version 5, and ExoPlayer plays it as it is.
- **A new take's Opus and MP3 are both made straight from Gemini's audio**, so neither is compressed twice. The 1,859 recordings we already had got their Opus from their MP3, the only copy there was.
- **Every MP3 stays on R2, as the original.** `recordings.json` lists each story's `sha256`, the MP3's, and its `opus_sha256`.
- **The stories file gives each recording's file `extension`**, `ogg` or `mp3`. Taking a story's `opus_sha256` out of `recordings.json` sends it back to its MP3 without a new app, in case an Opus sounds wrong.
- The manifest and the stories file go to format 5, because an app that reads format 4 always looks for an MP3.

## Alternatives considered

- **Opus at 20 or 16 kbit/s.** Another 45 or 85 MB smaller, which isn't worth the risk to the sound, as each step loses a little more.
- **MP3 or HE-AAC at 32 kbit/s.** About 360 MB, and MP3 sounds dull that low.

## Consequences

- The first download is about 415 MB with the images as they are.
- Phones that have the MP3s download every recording once more, about 270 MB, then delete the MP3s.
- `app/manifest/v4.json` is left pointing to the last format 4 stories. Only debug builds read it, and they get no more updates until they're updated.
- R2 holds both files for each story, about 1 GB in all.
