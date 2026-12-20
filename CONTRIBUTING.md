# Contributing

## Issues

The backlog lives in [GitHub issues](https://github.com/stuartizon/derech-agav/issues). Every user story, task, bug or chore is an issue before work starts. Larger pieces of work get a tracking issue with a checklist of sub-issues. Each issue says what's in scope, how we'll know it's done, and what it depends on.

A user story is the smallest piece of work that gives the user something: a thin vertical slice through every layer it needs (screen, logic and data) that you can try, test and demo on the phone. Split work into the thinnest slices that still do that, not by layer. An algorithm the app doesn't use yet isn't a story on its own; it ships with the smallest piece of screen that shows it working, even a debug-only one. Pipeline work counts when its output can be checked, such as a map file or a report.

## Test-first

Work is test-first by default, using red, green, refactor:

1. **Red**: write a failing test that describes the behaviour, run it, and see it fail for the expected reason. Commit the failing test on its own.
2. **Green**: write the simplest implementation that makes it pass. Commit.
3. **Refactor**: tidy the code and tests with everything green. Commit.

Changes with no testable behaviour, such as pure visual styling, docs and ADRs, or reviewed story text, may skip the test. Say why in the pull request. Visual changes still update the screenshots in `app/src/test/screenshots/` with `./gradlew recordRoborazziDebug` (from `app/`), so the pull request shows them before and after. Add a test to `ScreenshotsTest` for each new screen.

Location-dependent behaviour, such as street detection and unlocking, should be testable without walking: for example, by replaying recorded GPS tracks.

## Branches and pull requests

- Nothing is committed directly to `main`. Every change goes through a pull request.
- Branch from `main` with a short descriptive name that says what the change is, such as `street-detector`. Don't name branches after issue numbers.
- Commit little and often, one small, coherent step per commit.
- Pull requests are squash merged, so the title becomes the commit on `main` and follows the commit style below. The description says what changed, why, how it was tested, and `Closes #<issue>`.
- The repository settings should enforce this: allow only squash merging, require a pull request on `main` (and passing checks, once CI exists), and delete branches on merge.
- Keep pull requests small enough to review in one sitting. Split large issues into several, each a vertical slice you can try on the phone (see [Issues](#issues)), not one layer at a time.
- CI must pass. See [CI](#ci) below.
- Update the READMEs, this file and the ADRs in the same pull request as the change they describe.
- Leave issue and ADR numbers out of code and code comments, because they go stale. Say why in plain words in the code, and link issues and ADRs from the pull request and the docs.

## CI

GitHub Actions runs three workflows, each only when its own files change, a monthly one to refresh the OpenStreetMap data, three run by hand to translate the street guide, record the stories and find their images, and a small one to tidy up after pull requests. They call the same commands you run locally: Gradle for the app, the pipeline's `./go` (see [pipeline/README.md](pipeline/README.md#running-it)), and npm for the review site (see [review/README.md](review/README.md#running-it)).

- **App** (`app/`): builds the debug APK, bundling the map, street shapes and style the manifest names, runs Android lint and the unit tests. On `main` it also replaces the APK on the [Latest debug build](https://github.com/stuartizon/derech-agav/releases/tag/latest) pre-release. On a pull request it puts the APK on a `pr-<number>` pre-release and posts, then keeps updating, one comment on the pull request linking to it. The unit tests check each screen against its committed screenshot ([ADR 0022](docs/adr/0022-commit-screenshots-of-the-screens.md)). If a check fails, the run's `reports` artifact shows before, difference and after.
- **Pipeline** (`pipeline/`): the **check** job lints, type checks and tests the pipeline on a small hand-made map, and validates the map style. Then, on `main` when the map or street shapes build changed, or when run by hand from the Actions tab, the **publish-map** job builds the real Tel Aviv map and street shapes from the pinned OpenStreetMap extract, checks them and uploads them to Cloudflare R2 (see [pipeline/README.md](pipeline/README.md#the-map)). Then, on `main` when the stories, the map or its style change, or when run by hand on `main`, the **publish-manifest** job builds the stories' images from Commons, uploads the new ones, the stories file and the style to R2 and points the manifest the app checks to them and to the map, then writes when each story last changed for the review site (see [pipeline/README.md](pipeline/README.md#publishing-the-stories-and-the-map)).
- **Review site** (`review/`): runs the review site's tests, and on `main`, or when run by hand from the Actions tab on `main`, uploads it to R2, at [files.derechagav.com/review/index.html](https://files.derechagav.com/review/index.html) (see [review/README.md](review/README.md)).
- **Refresh OpenStreetMap data** (on the first of each month, or by hand from the Actions tab): downloads today's OpenStreetMap extract, keeps it on R2, adds rows for its new streets to the street index, builds and checks the map from it, and opens a pull request that pins it (see [pipeline/README.md](pipeline/README.md#the-openstreetmap-extract)).
- **Translate street guide** (by hand from the Actions tab, on any branch): runs `./go translate-street-guide` with the `ANTHROPIC_API_KEY` secret and commits the translation back to that branch, so a long run doesn't need your own computer (see [pipeline/README.md](pipeline/README.md#translating-it)).
- **Record stories** (by hand from the Actions tab, on any branch): runs `./go record-stories` with the `GEMINI_API_KEY` secret on the stories you name, uploads the new recordings to R2, and commits `pipeline/data/processed/recordings.json` back to that branch. Apps get the new recordings once the branch merges and the stories are published. It also puts a page on R2 for listening to the branch's recordings, linked in the run's summary, and with no stories named it only does that (see [pipeline/README.md](pipeline/README.md#recording-the-stories)).
- **Find images** (by hand from the Actions tab, on any branch): runs `./go find-images` with the `ANTHROPIC_API_KEY` secret on the stories you name, or every story with no image, and commits `pipeline/data/lookup/images.json` back to that branch, to be checked in its pull request. Then it builds the new images, uploads them to R2 and puts a page on R2 for checking the branch's images and their credits, linked in the run's summary. Untick "find" to only build the images and the page (see [pipeline/README.md](pipeline/README.md#finding-the-images)).
- **App pull request closed**: when a pull request closes or merges, deletes its `pr-<number>` pre-release and tag.

## Commit messages

We use [gitmoji](https://gitmoji.dev). Commit messages and pull request titles start with the emoji as a Unicode character, then an imperative summary in sentence case with no full stop:

```
✨ Add street detector confidence window
```

A failing test committed on its own uses ✅, for example `✅ Add failing test for corner GPS jitter`.

## Content changes

Story text, audio and portraits are reviewed in pull requests like code ([ADR 0019](docs/adr/0019-build-and-publish-content-in-ci.md)). Read the text diffs, listen to new or changed audio, and check new portraits before merging. Merging to `main` publishes.

## Architecture decision records

Significant decisions are recorded in [docs/adr/](docs/adr/README.md), one Markdown file each, numbered in sequence and copied from the template. Add one when choosing or changing a framework, library, service or data format, and list it in the index. Ways of working that we use across all repos, like the ones in this file, don't need ADRs. Records aren't rewritten once adopted: a changed decision gets a new record that supersedes the old one, with "Supersedes" and "Superseded by" lines on both, and the old one is marked as superseded in the index.
