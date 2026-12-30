# 0037. Show real pictures from Wikidata and Wikimedia Commons

Date: 2026-12-15

Supersedes [0017](0017-ai-portraits-from-photos-where-possible.md).

Superseded in part by [0042](0042-choose-images-by-hand-and-build-them-in-ci.md), for how pictures are chosen, kept and built, and pictures saved in the repo, and by [0047](0047-keep-the-finished-pictures-in-the-repo.md), for finding them with Claude in a workflow, and by [0048](0048-make-portraits-with-gemini-where-there-is-no-picture.md), for people with no good picture, and by [0050](0050-paint-every-storys-picture-with-gemini.md), for real pictures coming first.

## Context

Each story needs a picture of who or what it's about, for the players, the lock screen and the collection. ADR 0017 planned AI illustrations in a house style, based on photos where they exist. A trial on 23 varied stories, then a search over all 2,002, found that Wikidata has an entry with a picture on Wikimedia Commons for about 1,465 of them (73%): people, and also plants, places, buildings and objects. The photos themselves look good as they are, in colour or black and white, and show the real person.

The hard part is the right picture for the right story: people share names, and a search's first result was the wrong entry for 4 of the 21 trial stories that had a picture.

## Decision

- Show the real picture from Commons, as it is, cropped square. No AI illustration and no tint.
- Find each story's Wikidata entry by searching its English and Hebrew names, and let Claude pick the entry the story is about, checking dates and facts against the story's text, or none when it isn't sure. Haiku answers first and says whether it's sure; Opus answers again only where Haiku is unsure, which costs a fraction of asking Opus about every story. Its picture is the entry's Wikidata image (`P18`).
- Use only licences whose terms a credit meets: public domain, CC0, CC BY and CC BY-SA. The app credits each CC picture with its author and licence, in a plain caption under the portrait; public domain and CC0 pictures need no credit, and About says the pictures come from Wikimedia Commons.
- Crop around the face, found with OpenCV, with room for the whole head; otherwise the top of a tall picture or the middle of a wide one. 768 by 768 pixels, WebP, sharp in the full player on a large phone.
- Keep the pictures on R2 under their SHA-256, like the recordings, and list them in the stories file, so they download with the stories ([0035](0035-download-the-stories-from-the-manifest.md)).
- Run it by hand from a workflow, since Claude's answers cost money and Wikimedia limits shared cloud addresses, and check every picture on a review page before it merges.
- Stories with no usable picture keep their initials for now.
- A story's picture can be chosen by hand, as a Commons file, where Wikidata's picture isn't the best one, such as a painting where Commons has a photo. Claude isn't asked about those stories.
- A public domain picture that isn't on Commons, such as a page of a manuscript shared by the library that holds it, can be saved in the repo and chosen for a story, with its credit written by hand. Its licence is the work's, public domain, as Commons would record a faithful photo of a public domain artwork, not the library's licence for its photo.

## Alternatives considered

- **AI illustrations from photos ([0017](0017-ai-portraits-from-photos-where-possible.md)).** More consistent, but each costs money, can drift from the real likeness, and needs a style agreed first. Real photos are free, honest and already good.
- **A tint in the app's palette over every photo, to even out colour and black and white.** It didn't look better than the originals.
- **Unsplash or Pexels for things that aren't people.** Nothing links their photos to our stories, so every match would be by hand, they have nothing for most of the stories without a Commons picture (months, biblical figures, ideas), and Unsplash's terms expect images to load from its servers, which doesn't suit an app that works offline.
- **Taking the first search result without Claude.** Wrong for about one story in five in the trial.

## Consequences

- About a quarter of the stories have no picture yet, mostly rabbis, ideas, groups and places with no entry or no picture on Wikidata. What they show instead is still to decide.
- CC BY-SA pictures stay CC BY-SA after cropping, which is fine, since we don't mind sharing the crops on the same terms.
- A wrong match shows a real person's face on someone else's story, so the review page matters, and Claude is told to answer none when in doubt.
- Commons pictures can be deleted or relicensed. We keep our own copies on R2, with the credit as it was when we took it.
