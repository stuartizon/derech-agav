# 0027. Take street IDs from the national street register

Date: 2026-12-07

Superseded in part by [0033](0033-keep-stories-in-their-own-file-found-by-street-id.md), for the street shapes carrying each street's story, and [0044](0044-split-same-named-streets-far-apart-into-places.md), for one row per street name.

## Context

The app saves the streets you've walked on the phone ([0010](0010-no-accounts-progress-on-the-phone.md)), keyed by each street's permanent ID ([0016](0016-publish-content-as-versioned-json.md)). The street shapes are built from OpenStreetMap, which has no ID for a street, only for its ways, and ways are split, merged and renamed all the time. Names alone aren't stable either: OpenStreetMap's mappers fix spellings, and numbered streets get named.

## Decision

- A street's ID is its **code (סמל רחוב) in the national street register**, which the Population and Immigration Authority publishes on data.gov.il for free public use, with other names for each street. Tel Aviv-Yafo's rows are fetched by hand into `pipeline/data/raw/street-register.json` and committed.
- The pipeline keeps each street's ID in the committed **street index**, `pipeline/data/lookup/street-index.json`: one row per OpenStreetMap street name, with its ID, that name, the street guide entry that tells its story and its English name, and nothing else. One row per street keeps the two from drifting apart. Streets are matched to the register by Hebrew name, exactly or after setting aside spelling, punctuation, word order, titles and street types.
- **`build-street-index` drafts the rows** for streets that have none, from the committed register and street guide, and the refresh workflow runs it. The street shapes build only reads the street index, and fails on a street with no row, so a normal build never changes a committed file. The street index is curated: most rows have been fixed by hand or with Claude since they were drafted, and the command never redoes a row. A new row is a draft, marked `"draft": true`, unless its ID and its story both matched by exact name and it has an English name; the street shapes checks and the pipeline's tests fail while any row is a draft. How each new row matched goes in the refresh pull request's description, for the person checking it, not in the street index, since nothing reads it once the row is checked. New streets only come in with a refresh of the pinned OpenStreetMap extract ([0029](0029-build-the-map-from-a-pinned-openstreetmap-extract.md)), so its pull request carries the new rows to check.
- The street shapes carry each street's ID and the key of its story's guide entry, so the app needs only the street shapes and the translated guide, not the street index.
- Streets the register doesn't have, such as bridges, squares and newly named streets, get **IDs of our own**, from 100000 up.
- Streets that share a code share the ID only if they **touch**, or nearly: within 100 m, since pieces of one street in OpenStreetMap often stop short of each other at a junction. Separate places with one name get separate IDs, because walking one shouldn't color in the other.
- A street's ID is **never changed and its row never removed** once published, even if the street leaves OpenStreetMap.

## Alternatives considered

- **IDs of our own for every street.** Simpler, but the register already knows that "1096" is now "גילוץ דבורה ומנחם", and that "גולומב" and "גולומוב" are one street, so its codes survive renames that our own IDs would need a person to notice.
- **OpenStreetMap way or relation IDs.** Ways change too often, and few streets have relations.

## Consequences

- Most streets (about 87%) get their ID without a person checking. About 220 need checking by hand the first time, and new streets now and then after that.
- A new street in OpenStreetMap stops the street shapes being published until its row is no longer a draft. Most new streets will need a quick look, since only exact names are taken as they are, and streets named since 2005 have no entry in the guide.
- data.gov.il turns away some cloud machines, so the register is fetched on a person's computer, not in CI.
- The codes also tie each street to other government data, such as addresses, if that's ever useful.
