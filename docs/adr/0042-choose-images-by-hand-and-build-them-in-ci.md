# 0042. Choose the images by hand in a committed list, and build them in CI

Date: 2026-12-18

Supersedes in part [0037](0037-real-pictures-from-wikidata-and-commons.md) (how pictures are chosen, kept and built, and pictures saved in the repo) and [0034](0034-point-the-app-to-the-current-stories-with-a-manifest.md) (where pictures are on R2, and how the app checks them).

## Context

Finding the pictures wrote one committed file that mixed three things: Claude's picks, our choices by hand, and what the build made from them (each picture's SHA-256, credit and crop size). A choice made by hand lived in a second file and overrode the first. Every picture is checked by a person anyway, so the picks are really ours once checked, and the built details didn't need committing at all. Five pictures weren't on Commons and were kept in the repo with credits written by hand.

## Decision

- `pipeline/data/lookup/images.json` lists every story that has an image, by the story's Hebrew name, with only its English `name`, for people reading the file, the Commons `file`, and an optional `part`, the crop as left, top, width and height fractions. A story with no image is left out. Every entry is checked by hand in review, and edited by hand or by asking Claude.
- `find-images`, run by hand from the **Find images** workflow, asks Claude only about the stories not in the file, as [0037](0037-real-pictures-from-wikidata-and-commons.md) describes, and adds an entry for each story it finds a usable picture for. A story with no image is asked about again on each run.
- `build-images` names each image by a hash of what it's made from, its Commons file, its part, and the crop's size and version. So every image's name, its key, is known from the file alone. It's kept on R2 as `app/images/<key>.webp`, and only the images not there yet, found by listing that folder, are downloaded and cropped. Nothing else is kept to say what was built. A face is looked for only in an image with no part, since a part frames who or what the story is about. Every image's credit is read from Commons on each build.
- `build-images` runs in main CI, before the stories file is built, and fails if a file isn't on Commons or its licence can't be met. Nothing it builds is committed: the stories file is the only built list. Merging a choice publishes it.
- Every image comes from Commons. A public domain picture that isn't there yet is uploaded to Commons first.
- The stories file's `picture` gives the image's `key` and its credit. Since the key isn't a hash of the image's bytes, the app checks each image against the ETag R2 sends with it, the MD5 of its bytes, instead. Recordings are still checked against their SHA-256.

## Consequences

- Changing a story's image is a one-line edit, reviewed like any other, with no workflow to run. The Find images workflow can build the images and the review page without asking Claude, for free.
- Credits follow changes made on Commons, but a file deleted or relicensed there fails the build until its entry is changed.
- Images found by Claude for things that aren't people are cropped around a face too, if OpenCV finds one. Where that crop is worse, a `part` of the whole picture, `[0, 0, 1, 1]`, crops it as before, without a face; 32 images have one from the start.
- Changing the crop code means bumping its version, or the new crop never reaches images already on R2.
- The app relies on R2, and the Cloudflare domain in front of it, sending each file's MD5 as its ETag. That's true of files uploaded whole, as images are. An image that comes with no ETag isn't kept, so the download stops rather than show a picture it can't check.
