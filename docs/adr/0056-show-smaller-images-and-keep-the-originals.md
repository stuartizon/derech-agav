# 0056. Show smaller images, and keep the originals

Date: 2026-12-30

## Context

The app downloads every recording and image before the first walk ([0032](0032-download-every-recording-before-the-first-walk.md)). With the recordings in Opus ([0053](0053-play-the-recordings-in-opus.md)), that was about 415 MB, 143 MB of it the stories' 1,841 images: WebPs, 768 pixels square, at quality 82.

R2 has the only copies of the finished images ([0051](0051-keep-the-pictures-on-r2.md)), and some were chosen and cropped by hand.

## Decision

- **The app shows each story's image at WebP quality 50**, still 768 pixels square. That makes the images 67 MB. Side by side, even those that change the most are hard to tell from the originals.
- **Every original stays on R2.** `images.json` lists each image's `sha256`, the original's, and its `small_sha256`. Taking out a story's `small_sha256` sends it back to its original without a new app, in case one looks wrong.
- **`add-image` makes both files straight from the crop**, so neither is compressed twice. The images we already had got their smaller file from their original.
- The stories file's `key` names the smaller file. It's a new value, not a new shape, so the format stays 5.

## Alternatives considered

- **Quality 65.** 93 MB, for a difference that's hard to see.
- **640 pixels at quality 75.** 73 MB, so no smaller, with less detail.
- **AVIF.** Smaller again, but it needs Android 12, and the app supports Android 10.

## Consequences

- The first download is about 340 MB, down from about 870 MB before the recordings were in Opus.
- Phones that have the originals download every image once more, 67 MB, then delete the originals.
- The story groups' eight images stay as they are, at under half a megabyte in all.
