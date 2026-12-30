# 0051. Keep the pictures on R2, and list them in the repo

Date: 2026-12-25

Supersedes [0047](0047-keep-the-finished-pictures-in-the-repo.md).

## Context

The finished pictures were committed, because a few changed at a time and a pull request showed them ([0047](0047-keep-the-finished-pictures-in-the-repo.md)). Now every story is getting a painted picture ([0050](0050-paint-every-storys-picture-with-gemini.md)), so they come a hundred at a time, and about a thousand will replace one that's there. Git keeps every replaced picture, so the repo would grow from about 108 MB of pictures to roughly 250 MB, and deleting them later wouldn't make it smaller.

A painted picture is made once and paid for, like a recording. Recordings go straight to R2, and the repo lists their hashes.

## Decision

- The pictures are only on R2, as `app/images/<sha256>.webp`, where the app already gets them. `pipeline/data/lookup/images.json` lists each story's `sha256`, beside its credit and caption. The app doesn't change.
- `./go add-image` crops a picture, uploads it to R2 and lists its hash. Only the list is committed. Nothing points to a picture until the list is merged, so it can be uploaded before it's reviewed.
- Whoever adds pictures needs a Cloudflare API token that can edit R2. Claude's cloud sessions use one they can't read.
- Pictures are looked at when they're made, not in the pull request.
- The manifest is only published if every picture the stories file lists is on R2, as for recordings.
- The pictures that were in the repo are taken out. Its history stays as it is.

## Alternatives considered

- **Keep committing them.** The simplest to review, but every clone and CI run downloads pictures that git can never forget.
- **Upload from a GitHub workflow, where the R2 keys already are.** No new token, but the pictures would have to be committed to a branch, uploaded, and taken out again.
- **A separate repo for pictures.** It would grow just as big, and there would be two to keep in step.

## Consequences

- The repo stops growing with the pictures, and an old picture is still on R2 under its hash.
- R2 has the only copy of a new picture. One that was never on `main` can be deleted; the others are kept, for phones still downloading them and to go back to.
- The token can change or delete anything in the bucket, not only pictures.
