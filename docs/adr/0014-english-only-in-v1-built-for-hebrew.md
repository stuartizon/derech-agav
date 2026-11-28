# 0014. English only in v1, built so Hebrew can be added later

Date: 2026-11-28

## Context

The app is for tourists and locals. English is the priority, but Hebrew will be needed later, both on screen and in narration. The source text, the municipal street guide, is in Hebrew ([0018](0018-content-sources-and-credits.md)).

## Decision

- v1 ships in **English only**: interface, stories and narration.
- It's built so Hebrew can be added without a rewrite:
  - All interface text lives in Android string resources.
  - Layouts use start and end, not left and right, so Compose mirrors them for right-to-left.
  - Every piece of text and audio in the content database carries a language tag.
  - The original Hebrew guide text is kept in the database, though v1 doesn't show it.
- Street signs on screen still show the street's Hebrew name, because that's what's on the physical sign.

## Consequences

- No right-to-left layout or Hebrew narration to build or test for v1.
- Adding Hebrew later means translating the interface, reviewing the Hebrew stories and running the speech step in Hebrew.
- The Rubik font already covers Hebrew.
