# 0008. Narrate with pre-generated cloud text-to-speech

Date: 2026-11-28

## Context

Listening is the main experience: most people use the app with headphones in and the phone in a pocket. A human narrator is out of budget for now. The alternatives are generating audio in advance with a cloud speech service, or having the phone read the text aloud with Android's built-in text-to-speech.

## Decision

- **v1 narration is generated in advance** by a cloud text-to-speech service, as part of the content pipeline, and shipped as audio files ([0009](0009-download-the-whole-citys-audio.md)).
- The pipeline keeps a **pronunciation lexicon** for names (Dizengoff, Ahad Ha'am and so on). A story is listened to once and regenerated after fixes.
- **The first test app uses on-phone text-to-speech**, so stories can be heard on real walks before the pipeline exists.
- Which service to use is still open: try two or three on the same story, judging naturalness and name pronunciation.

## Alternatives considered

- **On-phone text-to-speech for v1.** No audio files, downloads or storage, instant content updates, and Hebrew almost for free later. Rejected for v1 because the voices sound noticeably more robotic, vary by phone maker, mispronounce names in ways we can't fix, and make seeking and progress bars awkward. It remains the fallback before audio has downloaded.

## Consequences

- Better, consistent voice quality, and control over pronunciation.
- Audio files have to be built, stored, hosted and downloaded.
- Changing a story's text means regenerating its audio.
- The chosen service's terms must allow use in a published app.
