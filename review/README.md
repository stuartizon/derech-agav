# Review site

A small website, at [files.derechagav.com/review/index.html](https://files.derechagav.com/review/index.html), for checking the published stories without the app. Every story is in a grid, with its image, name, number and a play button. **Text** under a story opens its text, with the image's caption, if it has one, and when the story last changed. The story playing has a player at the bottom of the page, for skipping through it. **Sort**, at the top, orders the stories by number, as when the page opens, by when they last changed, newest first, or from A to Z, in the same order as My Tel Aviv (Dizengoff under D). Search finds stories by name, text or number, and **No image only** shows the stories still without an image. A link to a story, such as `index.html#409`, opens the page at it, and its number is that link. On a phone, a story's number shows only while its text is open, to leave room for the name.

It shows what the app downloads. It reads the manifest the app reads, then the stories file the manifest names, and plays the recordings and shows the images from the same place. So it changes as soon as stories are published from `main`, with nothing of its own to upload. The stories file has no dates, so when each story last changed comes from `review/edited.json`, which the pipeline writes each time it publishes the stories: a story whose text, recording or image differs from the stories published before it changed then, and the others keep their date, or, with none yet, the time their recording was taken.

## How it's built

Plain HTML, CSS and JavaScript, with no framework and no build step, kept on R2 under `review/`, beside what the app downloads. Being on the same site as the manifest and the stories file lets the page read them.

| File | What |
| --- | --- |
| `public/` | The page: `index.html`, `style.css`, `app.js` for the page itself, `stories.js` for what it shows, kept apart so the tests can run it, and `favicon.svg`, the app's icon for the browser tab |
| `test/` | Tests, run with Node's own test runner |
| `vite.config.js` | Settings for Vite's dev server, which serves the page on your own computer, for trying changes. Nothing is built |

## Running it

With Node 22 or later, from this folder:

```sh
npm test     # run the tests
npm start    # serve the page with Vite on http://localhost:8000/review/, with the live stories
```

The **Review site** workflow runs the tests on pull requests that change this folder, and uploads `public/` to R2 when it changes on `main`.
