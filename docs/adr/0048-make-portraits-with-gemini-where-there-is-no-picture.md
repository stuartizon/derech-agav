# 0048. Make portraits with Gemini where there's no good picture

Date: 2026-12-22

Supersedes in part [0037](0037-real-pictures-from-wikidata-and-commons.md) (no AI illustration).

Superseded by [0050](0050-paint-every-storys-picture-with-gemini.md).

## Context

The app shows real pictures, mostly from Wikimedia Commons. Some people from before photography have none, and the app showed their initials. Others have a poor one, such as a coin or a rough woodcut, or a stand-in, such as the letter Alef for the grammarian Aaron Ben Asher.

## Decision

- A good real picture comes first. A person from before photography who has none, or only a poor one, can have a portrait made with Google Gemini. A poor picture that shows their face, and is in the public domain, can be attached for the likeness.
- The portraits share one style, a 1930s gouache illustration in muted colors: clearly painted, so it doesn't pass for a real likeness, not in the app's own colors, and not far from the real pictures beside it.
- The prompt that describes the style is in the repo ([Gemini portraits](../gemini-portraits.md)). The style comes from its words alone, with no earlier portrait attached as a reference.
- Portraits are made by hand in Gemini, one at a time, and added and reviewed like any other picture ([0047](0047-keep-the-finished-pictures-in-the-repo.md)).
- The app credits each one under the picture as "Artist's impression, made with Gemini", and About says some pictures are made this way. In `images.json`, `author` is `Artist's impression` and `licence` is `made with Gemini`. There's no `source`, since the picture didn't come from anywhere.

## Alternatives considered

- **AI illustrations for every story.** Too expensive, and the real pictures are good.
- **An engraving.** Too different from the real pictures.
- **A black and white photo look.** It would pass for a real photo of someone who was never photographed.

## Consequences

- The credit needs no change to the stories file or the app's code: the app already shows any licence that isn't public domain or CC0.
- The face is invented, so the credit has to stay with the picture wherever it's shown large.
- Gemini never gives the same picture twice, so the committed picture is the only copy of a portrait.
