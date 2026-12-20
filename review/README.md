# Review site

A small website, at [review.derechagav.com](https://review.derechagav.com), for checking the published stories without the app: every story on one page, with its picture and credit next to its recording, and its text. Search finds stories by name, text or number, and **No picture only** shows the stories still without a picture.

It shows what the app downloads. It reads the manifest the app reads on `files.derechagav.com`, then the stories file the manifest names, and plays the recordings and shows the pictures from there. So it changes when stories are published from `main`, with no deploy of its own.

## How it's built

Plain HTML, CSS and JavaScript, with no framework and no build step, served by Cloudflare Workers:

| File | What |
| --- | --- |
| `public/` | The page: `index.html`, `style.css`, `app.js` for the page itself, and `stories.js` for what it shows, kept apart so the tests can run it |
| `src/worker.js` | The Worker. Cloudflare serves `public/` without it; it only answers `/files/...`, with that file from `files.derechagav.com`, because a browser only lets a page read JSON from its own site unless the other site allows it |
| `wrangler.jsonc` | Cloudflare's settings for the site, including its domain |
| `test/` | Tests, run with Node's own test runner |

## Running it

With Node 22 or later, from this folder:

```sh
npm test                               # run the tests
npx --yes wrangler@4.176.0 dev         # serve the site on http://localhost:8787, reading the live stories
```

The **Review site** workflow runs the tests on pull requests that change this folder, and deploys the site when it changes on `main`.

## Setting it up in Cloudflare

Done once, in the Cloudflare account that has the bucket and `derechagav.com`:

1. Under **My Profile**, **API Tokens**, create a token from the **Edit Cloudflare Workers** template, for this account and the `derechagav.com` zone.
2. Add it to the repository's Actions secrets as `CLOUDFLARE_API_TOKEN`. The workflow uses the `R2_ACCOUNT_ID` variable as the account.
3. Run the **Review site** workflow from the Actions tab on `main`. The first deploy creates the Worker and `review.derechagav.com`.
