# 0017. Generate portraits with AI, from photos where possible

Date: 2026-11-28

Superseded by [0037](0037-real-pictures-from-wikidata-and-commons.md).

## Context

Each person needs a portrait for the person screen, the street teaser and the collection. There are around 1,500 people in Tel Aviv, too many to illustrate by hand. Some, such as rabbis from centuries ago, have no photos at all. The visual style is bright and playful, but some streets honour Holocaust victims, fallen soldiers or victims of terror.

## Decision

- Generate portraits with an AI image model, in one locked house style: a fixed prompt template, a reference image set and the app's palette.
- Where a suitable public-domain photo exists, the portrait is **based on that photo**, for a real likeness.
- Where there's no photo, use a **symbolic** illustration (a silhouette, objects, their town or era) or a known traditional portrait, rather than an invented face. Invented likenesses are labelled "artist's impression".
- Each person has a **tone** in the content ([0016](0016-publish-content-as-versioned-json.md)): sombre subjects get a restrained variant of the style.
- Every portrait is reviewed by hand before publishing.
- Which image model to use is still open. Its terms must allow use in a published app.

## Consequences

- Portraits are consistent and affordable at city scale.
- Generation and review are a pipeline step ([0013](0013-build-the-content-pipeline-in-python.md)), with the photo source and licence recorded for each portrait ([0018](0018-content-sources-and-credits.md)).
- Avoiding invented faces for revered religious figures also avoids sensitivity about images of them.
