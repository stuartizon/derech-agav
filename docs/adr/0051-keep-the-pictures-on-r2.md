# 0051. Keep the pictures on R2, and list them in the repo

Date: 2026-12-25

Supersedes [0047](0047-keep-the-finished-pictures-in-the-repo.md).

## Context

The finished pictures were committed, because a few changed at a time and a pull request showed them ([0047](0047-keep-the-finished-pictures-in-the-repo.md)). Now every story is getting a painted picture ([0050](0050-paint-every-storys-picture-with-gemini.md)), so they come a hundred at a time, and about a thousand will replace one that's there. Git keeps every replaced picture, so the repo would grow from about 108 MB of pictures to roughly 250 MB, and deleting them later wouldn't make it smaller.

A painted picture is made once and paid for, like a recording. Recordings go straight to R2, and the repo lists their hashes.

The keys to R2 are only in GitHub, so whoever adds a picture can't upload it themselves.

## Decision

- The pictures are only on R2, as `app/images/<sha256>.webp`, where the app already gets them. `pipeline/data/lookup/images.json` lists each story's `sha256`, beside its credit and caption. The app doesn't change.
- `./go add-image` crops a picture into `pipeline/data/new-images/` and lists its hash. The picture is committed on a branch only to get it to GitHub: on the pull request, the Story pictures workflow uploads it to R2 and takes it out of the branch. Pull requests are squash merged, so it never reaches `main`.
- The workflow puts a page of the pull request's new and changed pictures on R2, and links it in a comment, since the pull request no longer shows them.
- The manifest is only published if every picture the stories file lists is on R2, as for recordings.
- The pictures that were in the repo are taken out. Its history stays as it is.

## Alternatives considered

- **Keep committing them.** The simplest to review, but every clone and CI run downloads pictures that git can never forget.
- **A separate repo for pictures.** It would grow just as big, and there would be two to keep in step.

## Consequences

- The repo stops growing with the pictures, and an old picture is still on R2 under its hash.
- R2 has the only copy of a new picture. Nothing deletes files there.
- Merging a pull request before the workflow has taken its pictures out puts them in `main`'s history.
- GitHub keeps a pull request's own commits, with the pictures in them, but a clone doesn't download those.
- The commit that takes the pictures out doesn't start the checks again, so they're on the commit before it.
