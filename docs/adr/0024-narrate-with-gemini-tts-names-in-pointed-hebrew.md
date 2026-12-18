# 0024. Narrate with Gemini TTS, with Hebrew names written in pointed Hebrew

Date: 2026-12-02

## Context

[0008](0008-narrate-with-pre-generated-cloud-tts.md) chose pre-generated cloud text-to-speech but left the service open. We compared services on three guide entries (Meir Dizengoff, Rachel and Shalom Shabazi), each read with its spoken intro ("You're on Rachel Street, named after Rachel."), and judged the voice, the reading pace and the names.

The names are the hard part. An English voice reads Rachel as the English name, not Ra-KHEL with a Hebrew chet, and the guide has around 1,800 entries full of Hebrew names and places.

## Decision

- **Gemini TTS through the Gemini API**, model `gemini-3.8-flash-tts`, with the prebuilt voice **Sadaltager**: a British male voice. A British voice reading the app's American English text is fine; the spelling and the accent don't need to match.
- **The direction goes in the request's style field** (`speechMetadata.style`), not in the text, because the model reads the text verbatim. The direction asks for a calm, warm, unhurried British museum-guide narrator who says the Hebrew words as a native Israeli speaker would.
- **Audio keeps the voice's natural pace.** It isn't sped up or slowed down. The pipeline only cuts the short burst of noise the model leaves at the very end of each clip.
- **Hebrew names and places are written in Hebrew letters with vowel points (niqqud) in the spoken text**, for example שַׁבָּזִי and תֵּל אָבִיב inside the English sentence. The points matter: without them, letters like ב can be read as b or v, and the model guesses differently each time. This is the pronunciation lexicon [0008](0008-narrate-with-pre-generated-cloud-tts.md) calls for.
  - The lexicon is a committed file, `pipeline/data/lookup/word-pointing.json`, mapping each English name to its pointed Hebrew, reviewed in pull requests like story text. It's kept by hand, or by asking Claude to edit it, from the Hebrew guide, which already has every name in Hebrew. No pipeline step drafts it.
  - The guide itself is mostly unpointed: only about one heading in nine has vowel points, and then only partly, on unusual or foreign names. Where it does point a name, that is the lexicon's starting point.
  - The spoken text is only used to make audio. The text shown in the app keeps the English names.
- **The input hash** ([0019](0019-build-and-publish-content-in-ci.md)) covers the spoken text after the lexicon is applied, the model, the voice and the direction. Fixing one name's pointing only regenerates the stories that use that name.
- **No audio is generated until a story's text is final.** Every edit after generation costs another take, so the story text is reviewed and settled first.
- The pipeline needs a paid Gemini API key. The free tier allows only 10 requests a day.
- Stories are recorded through Gemini's Batch API, at half the price, since one request at a time on a paid key is held to about 100 takes a day.
- Each take is checked by Gemini listening to it beside its text, and taken again if a name or word comes out wrong or the text is said twice, so a person listens first to the takes still flagged.

## Alternatives considered

- **ElevenLabs `eleven_v4`.** Slightly the best quality, and it returns per-word timestamps that would make read-along highlighting easy. It costs about $115 for the whole guide against roughly $25 to $45 for Gemini, which isn't worth it for v1. If read-along is added later, we would regenerate all the audio with ElevenLabs then.
- **ElevenLabs Flash v2.5.** Cheaper, but the quality wasn't good enough.
- **Google Cloud Chirp 3 HD.** About $35 for the guide, but the reading felt hurried and the voices less natural. A Hebrew (he-IL) voice reading the English text gave an Israeli accent throughout, which we didn't want.
- **OpenAI `gpt-4o-mini-tts`.** OpenAI retires its speech models on January 6, 2027, and the replacement it suggests doesn't work with its speech endpoint.
- **Names as IPA or English respellings.** IPA made Rachel sound like "Rashelle", and respellings like "Rah-KHEL" sounded unnatural. Hebrew letters without vowel points worked well for most names, but Shabazi came out as both "Shavazi" and "Shabzi".
- **Read-along by aligning the Gemini audio to the text afterwards**, for example with Whisper's word timestamps. Rejected as too much work for v1.

## Consequences

- Narrating the whole guide costs roughly $25 to $45 at current prices, about 21 hours of audio.
- There are no word timestamps, so read-along can't be added without regenerating the audio with a service that provides them.
- The lexicon is extra review work: every Hebrew name needs its pointing checked once, by someone who reads Hebrew.
- The model is in the input hash, so moving to a newer Gemini model regenerates everything. Gemini's TTS models change often, so a model being retired would force this.
- Gemini's terms for the paid API must allow the audio to be published in the app.
