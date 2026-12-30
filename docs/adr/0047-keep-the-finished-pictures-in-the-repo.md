# 0047. Keep the finished pictures in the repo

Date: 2026-12-22

Supersedes [0042](0042-choose-images-by-hand-and-build-them-in-ci.md), and in part [0037](0037-real-pictures-from-wikidata-and-commons.md) (finding pictures with Claude in a workflow).

Superseded by [0051](0051-keep-the-pictures-on-r2.md).

## Context

The repo listed which Commons file each story's picture came from, and sometimes which part of it to use, and CI downloaded, cropped and credited the pictures when it published the stories. Nobody saw a crop until it was built, so bad ones, such as a head cut off at the hair, went live. Fixing one meant working out fractions of a photo that wasn't there to look at, and changing the crop rule cropped every picture again. Publishing also depended on Commons answering.

Most stories that Commons has a picture for now have one, so pictures change a few at a time, each chosen by a person.

## Decision

- Each story's finished picture is committed, as a 768 by 768 WebP named by the story's number, `pipeline/data/images/<number>.webp`. The first ones are the crops that were live.
- `pipeline/data/lookup/images.json` gives each one's credit by the story's number: `source`, a link to where the photo came from, `author` and `licence`. It doesn't say how the picture was cropped, since the picture is there. The photo it was cropped from isn't kept.
- A photo is found, chosen and cropped by hand or with Claude, not in GitHub Actions. `./go add-image` crops it and lists its credit, and refuses a licence the app can't meet.
- CI makes no request to Commons. It uploads the pictures not on R2 yet, each as `app/images/<sha256>.webp`, and the stories file's `key` is that SHA-256. So a story's new picture has a new name, and apps download it. The app's side doesn't change: it still doesn't check a picture against its key.

## Consequences

- A picture is seen in its pull request before it goes live, and git keeps the old ones.
- A change to the crop rule only affects pictures added after it. Cropping an old picture differently means getting its photo again, from its `source`.
- The pictures add about 96 MB to the repo, and each one replaced adds about 80 KB more.
- Credits are copied when a picture is added, so they don't follow later changes on Commons.
- A photo no longer has to be on Commons, but its licence and source still have to be known.

## Alternatives considered

- **Upload finished pictures straight to R2 and commit only the credits.** The repo stays small, but whoever adds a picture needs keys to R2, and the picture isn't in the pull request.
