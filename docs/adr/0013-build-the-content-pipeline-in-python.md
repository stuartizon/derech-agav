# 0013. Build the content pipeline in Python

Date: 2026-11-28

## Context

Content is built by an offline pipeline, not in the app. It runs in CI ([0019](0019-build-and-publish-content-in-ci.md)). The pipeline parses the municipal street guide, matches entries to OpenStreetMap streets, translates them and writes teasers and full stories, generates audio and portraits, and builds the content files and bundles. Its only contract with the app is its output ([0016](0016-publish-content-as-versioned-json.md)), so its language doesn't affect the app.

## Decision

Write the pipeline in **Python**, in `pipeline/`:

- `uv` for the environment and dependencies, and `pyproject.toml`.
- `ruff` to lint and format, `pyright` to type check, and `pytest`.
- It runs in **Docker**, locally and in CI: a `pipeline/Dockerfile` pins Python, uv and the dependencies. External tools run in containers of their own, from their official images pinned by digest in `docker-compose.yml` at the root of the repo, such as Planetiler ([0004](0004-maplibre-with-offline-openstreetmap-tiles.md)). Each step runs in its own container with the repo mounted, and steps pass files to each other through it. A bash script, `./go` at the root of the repo, holds shortcuts that developers and CI both use. Developers need only Docker.
- Likely libraries: `pyosmium` or `osmnx` for the OpenStreetMap extract, `shapely` and `pyproj` for geometry, `requests` for the Wikisource API, and `pydantic` for content models, which also export the JSON Schema in `schema/`.

## Alternatives considered

- **TypeScript on Node.** Already fluent and perfectly capable at this scale. Rejected because Python has the strongest libraries for map data, text processing and the AI and speech services, and the pipeline is a deliberate chance to build Python skills.

## Consequences

- The best-supported libraries are available for each pipeline step.
- There's a learning curve, contained to an offline tool where mistakes are cheap.
- The repo has two toolchains, Gradle and uv, each with its own CI ([0002](0002-one-monorepo.md)).
- Local runs and CI use the same environment, so there are no "works on my machine" differences. Running the pipeline needs Docker, and the app is built outside it, with Gradle as usual.
