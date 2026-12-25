# 0050. Paint every story's picture with Gemini, in one style

Date: 2026-12-25

Supersedes [0048](0048-make-portraits-with-gemini-where-there-is-no-picture.md), and in part [0037](0037-real-pictures-from-wikidata-and-commons.md) (real pictures come first).

## Context

Gemini painted the portraits of 198 people from before photography in one gouache style ([0048](0048-make-portraits-with-gemini-where-there-is-no-picture.md)). They look like one set, and the ones that show a scene from the person's story say more than a face does. Beside them, the photos, engravings and paintings of other stories look like a mix, and about 620 stories still have no picture, most of them about places, plants, trades, communities and words.

Gemini's API has become cheap enough to paint them all: the first 50 cost about $1.50, including the ones done again.

## Decision

- Every story gets a picture painted with Google Gemini in the one gouache style, whatever it's about: people, places, things, events and words.
- Stories with no picture come first. The ones with a real picture keep it until a painted one replaces it.
- Each picture shows the person, thing, place or event the name is about, simply and close up, with no invented side story. Someone whose face is known is painted from a real picture of them.
- They're painted through Gemini's API in batches, which halves the price. Each prompt has a finished portrait attached as a guide to the style, never to what's in it. The prompt and settings are in [Gemini pictures](../gemini-portraits.md).
- Someone looks at every picture before it's added, and does the bad ones again. They're then cropped, committed and reviewed like any other picture ([0047](0047-keep-the-finished-pictures-in-the-repo.md)).
- The app shows a caption under each one, a few words on what the picture shows, in place of a credit. One with no caption yet says "Artist's impression, made with Gemini". About says the pictures are made with Gemini. In `images.json`, `author` is `Artist's impression` and `licence` is `made with Gemini`, with no `source`.

## Alternatives considered

- **Paint only people from before photography, and keep real pictures for the rest.** Accurate and free, but the pictures don't look like one app, and many stories have nothing to show.
- **Paste each prompt into the Gemini app by hand.** Free, but too slow for some 1,650 stories.
- **A cheaper model, Nano Banana 2.1.** In a test on 12 stories more of its pictures went wrong, and it drifted toward a cartoon.

## Consequences

- Painting is a paid step. It's never part of a build, and gets a cost estimate first.
- A painted scene can show something the story doesn't tell, and most painted faces are invented, so the caption says what the picture shows, and About that it's an artist's impression.
- Gemini never gives the same picture twice, so the committed picture is the only copy.
- Photos keep their own credits for as long as the app shows them.
