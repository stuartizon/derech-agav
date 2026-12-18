# 0043. Give each story a permanent number

Date: 2026-12-18

Supersedes in part [0033](0033-keep-stories-in-their-own-file-found-by-street-id.md), for using the guide entry's Hebrew heading as the story's ID.

## Context

A story was known everywhere by its street guide entry's Hebrew heading, such as `דיזנגוף, מאיר`: in the stories file, the street index, the translation, the list of recordings, the images file and the app. A heading is long, can change when a mistake in the guide is fixed, and isn't unique: three headings (הבימה, גן מאיר, יעקב) each head two entries with different text, so their translations, recordings and images got mixed up.

## Decision

- **Each entry in the street guide has a permanent `id`**, a number, written first in its fields in `pipeline/data/raw/street-guide.json`. The first fetch numbered the entries 1, 2, 3 and so on in the guide's order.
- **`fetch-street-guide` keeps every entry's ID on later fetches.** An entry keeps the ID of the entry in the last fetch with the same heading and text, or else the same heading, or else the same text, as when a heading is fixed. Any other entry gets the next number. The file's `last_id` is the highest ever given, so the ID of an entry that's gone is never given to another, as street IDs never are ([0027](0027-street-ids-from-the-national-street-register.md)).
- **Everything that refers to a story uses its ID**: the translation's `id`, the street index's `story` (in place of `guide_entry`), the keys of the recordings and images files, and the stories file's `id`. The translation keeps the entry's heading in `he_name`, and the images file its English `name`, to read by. Commands still take a story by its English or Hebrew name.
- **The stories file goes to format 3, and the manifest to `app/manifest/v3.json`**, since a story's `id` is now a number and an older app reads it as a string.

## Alternatives considered

- **Keep the IDs in a list of their own in `pipeline/data/lookup/`.** It would keep `data/raw/` to copies of outside data only, but it would still need the heading to find each entry, and new entries would need adding by hand. The fetch writes the IDs, so nothing in `data/raw/` is edited by hand.

## Consequences

- A heading can be fixed in the guide without the story losing its streets, recording or image.
- The street index, recordings and images files are harder to read by eye: a story is a number. The translation has both, to look one up.
- The stories that shared a heading get their own respelling the next time the guide is translated, since before they were respelled as one.
