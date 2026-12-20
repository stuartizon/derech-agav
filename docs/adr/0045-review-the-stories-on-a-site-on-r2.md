# 0045. Review the stories on a small site on R2

Date: 2026-12-20

## Context

Checking the stories meant opening the app street by street, or two separate pages on R2: one for the recordings, made by the **Record stories** workflow, and one for the images, made by **Find images**. Each page was made only when its workflow was run by hand, for the branch it ran on, so a change made by editing `images.json` and merging didn't show on either. A story's picture and recording were never seen together.

The stories, recordings and pictures are already on R2 at `files.derechagav.com`, and the manifest names the published stories file.

## Decision

- One review site shows every published story with its picture and credit, its recording and its text, with search and a filter for stories with no picture.
- It's plain HTML, CSS and JavaScript in `review/`, with no framework and no build step, tested with Node's own test runner.
- It reads the manifest the app reads, then the stories file it names, in the browser. So it shows what the app downloads, and changes when stories are published, with nothing of its own to rebuild.
- The stories file has no dates, so the pipeline also writes `review/edited.json` when it publishes the stories, saying when each story last changed: when its text, recording or picture first differed from the stories published before, or, before there were dates, when its recording was taken. The site can sort by it.
- It's kept on R2 under `review/`, at `files.derechagav.com/review/index.html`, on the same site as the files it reads, so the bucket needs no CORS rule. The **Review site** workflow uploads it when `review/` changes on `main`, with the R2 keys CI already has.

## Alternatives considered

- **A page built by the pipeline on each publish**, like the recordings and images pages. It would need building on every publish and for every branch, for the same page.
- **Cloudflare Workers static assets at `review.derechagav.com`**, with a small Worker passing the JSON through from `files.derechagav.com`. It gives a nicer address, but adds a Worker, a Cloudflare API token and a service to look after, for a static page.

## Consequences

- Reviewing what's published needs only a browser.
- R2 doesn't serve `index.html` for a bare folder, so the address names the file.
- The site is public, like the files it shows, and asks search engines not to list it.
- A page for each pull request's stories, showing what changed since `main`, comes next: the pipeline will publish the branch's stories file for the site to read.
- The repo has a third language, JavaScript, kept to a few small files.
