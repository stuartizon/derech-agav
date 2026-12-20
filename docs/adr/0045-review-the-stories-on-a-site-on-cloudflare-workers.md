# 0045. Review the stories on a site on Cloudflare Workers

Date: 2026-12-20

## Context

Checking the stories meant opening the app street by street, or two separate pages on R2: one for the recordings, made by the **Record stories** workflow, and one for the images, made by **Find images**. Each page was made only when its workflow was run by hand, for the branch it ran on, so a change made by editing `images.json` and merging didn't show on either. A story's picture and recording were never seen together.

The stories, recordings and pictures are already on R2 at `files.derechagav.com`, in the same Cloudflare account as the `derechagav.com` domain, and the manifest names the published stories file.

## Decision

- One review site, at `review.derechagav.com`, shows every published story with its picture and credit, its recording and its text, with search and a filter for stories with no picture.
- It's plain HTML, CSS and JavaScript in `review/`, with no framework and no build step, tested with Node's own test runner.
- It reads the manifest the app reads, then the stories file it names, in the browser. So it shows what the app downloads, and changes when stories are published, with no deploy of its own.
- It's served by Cloudflare Workers static assets. A small Worker answers `/files/...` with that file from `files.derechagav.com`, so the page reads the JSON from its own site and the bucket needs no CORS rule. Recordings and pictures load straight from `files.derechagav.com`.
- The **Review site** workflow deploys it with Wrangler when `review/` changes on `main`, with a Cloudflare API token in the `CLOUDFLARE_API_TOKEN` secret.

## Alternatives considered

- **A static page built by the pipeline and uploaded to R2**, like the recordings and images pages. It would need building on every publish and for every branch, and couldn't search or filter without the same JavaScript.
- **Cloudflare Pages.** Cloudflare now steers new sites to Workers static assets, which does the same for a static site and also runs the Worker.
- **A CORS rule on the bucket**, instead of the Worker, so the page reads the JSON from `files.derechagav.com` itself. It would be a setting made by hand in the dashboard, outside the repo, and one more to keep right when the domain changes.

## Consequences

- Reviewing what's published needs only a browser.
- The site is public, like the files it shows, and asks search engines not to list it.
- A page for each pull request's stories, showing what changed since `main`, comes next: the pipeline will publish the branch's stories file for the site to read.
- The repo has a third language, JavaScript, kept to a few small files.
