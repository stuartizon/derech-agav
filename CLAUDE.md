# CLAUDE.md

Guidance for Claude working in this repository. The README, the app's README and CONTRIBUTING.md, imported below, cover the project, structure, how to build the app and how we work. Read [pipeline/README.md](pipeline/README.md) before working on the pipeline, and [review/README.md](review/README.md) before working on the review site. Follow them as written. This file adds what they don't say.

@README.md

@app/README.md

@CONTRIBUTING.md

## Working on a change

- If no GitHub issue exists for the work, create one before starting.
- Never commit to `main`. Create a branch with a descriptive name (not an issue number), and open a pull request.
- Follow red, green, refactor. Commit the failing test on its own with ✅ before writing the implementation, so the pull request shows the test came first. CI on the pull request must be green, not every intermediate commit.
- Commit messages and pull request titles use gitmoji as a Unicode character, then an imperative summary in sentence case, with no Conventional Commits prefix and no issue number.

## Things to keep in mind

- Street and person IDs in the content are permanent ([ADR 0016](docs/adr/0016-publish-content-as-versioned-json.md)). Never renumber or reuse them, because user progress depends on them.
- Never log, send or store location, or the IDs of streets or stories a user has played, anywhere off the phone ([ADR 0015](docs/adr/0015-no-analytics-crash-data-from-android-vitals.md)). Location permission is "while using the app" only ([ADR 0011](docs/adr/0011-location-only-while-using-the-app.md)).
- Don't regenerate audio for stories that haven't changed. It's keyed by input hash and costs money ([ADR 0019](docs/adr/0019-build-and-publish-content-in-ci.md)).
- Don't crop a story's picture again unless asked to. The pictures on R2 are the finished ones, some chosen and cropped by hand, and the only copies ([ADR 0051](docs/adr/0051-keep-the-pictures-on-r2.md)).

## Other guidance

- Keep this file in step with the READMEs, CONTRIBUTING.md and the ADRs. Anything a human developer needs goes in those, not here; nobody should have to read this file to work on the repo.
- When writing an ADR, record where the decision landed, not the conversation that led to it. Only list alternatives that were actually considered.
