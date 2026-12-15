# 0018. Source content from the municipal street guide and OpenStreetMap

Date: 2026-11-28

Its source for streets named since 2005 is superseded by [0031](0031-streets-named-since-2005-from-the-municipality-s-pdf.md), and its portraits and their credits by [0037](0037-real-pictures-from-wikidata-and-commons.md).

## Context

Stories need an authoritative account of who each street is named after, and the app needs street geometry. Both must be legally usable in a published app, with the right credits.

## Decision

- **Stories** start from the Tel Aviv-Yafo Municipality's street guide (*מדריך הרחובות*, by Yehiam Padan, 2nd edition 2005), which is free to use with credit to the municipality. It's parsed from the Hebrew Wikisource copy, and also available as per-letter PDFs on tel-aviv.gov.il. Gaps, including streets named since 2005, are filled from Wikidata and Wikipedia.
- **Street geometry and names** come from OpenStreetMap, including `name:etymology:wikidata` where present.
- **Portrait source photos** come from Wikimedia Commons, preferring public domain. The source and licence are recorded for each one.
- **Credits** in the app: "© OpenStreetMap contributors" on the map; the municipality's credit on story text; "artist's impression" on invented portrait likenesses.
- **Still to confirm by email with the municipality:** that translating and rewriting the guide's text counts as permitted use.

## Consequences

- The guide is Hebrew only, so translation is a core pipeline step ([0014](0014-english-only-in-v1-built-for-hebrew.md)).
- Matching guide entries to OpenStreetMap streets needs Hebrew name normalisation and manual fixes.
- Share-alike photo licences could carry over to derived portraits, which is why public domain is preferred.
