# Pipeline

The offline content pipeline, in Python ([ADR 0013](../docs/adr/0013-build-the-content-pipeline-in-python.md)). It runs in CI ([ADR 0019](../docs/adr/0019-build-and-publish-content-in-ci.md)), and can be run locally while developing.

It runs in Docker, so the only thing to install is [Docker](https://docs.docker.com/get-docker/). `Dockerfile` pins the whole environment: Python, [uv](https://docs.astral.sh/uv/), Java and Planetiler. `docker-compose.yml` at the root of the repo runs it with the repo mounted, and CI runs the same commands. From the root of the repo:

```sh
docker compose build pipeline                              # build the image, after changing the Dockerfile or dependencies
docker compose run --rm pipeline uv run ruff check         # lint
docker compose run --rm pipeline uv run ruff format        # format
docker compose run --rm pipeline uv run pyright            # type check
docker compose run --rm pipeline uv run pytest             # run tests
```

Commands run in `pipeline/`, so paths in them are relative to it.

## The map

`build-map` builds the offline Tel Aviv map, `tel-aviv.pmtiles`, from an OpenStreetMap extract with [Planetiler](https://github.com/onthegomap/planetiler) ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)):

```sh
curl -L -o pipeline/israel.osm.pbf https://download.geofabrik.de/asia/israel-and-palestine-latest.osm.pbf
docker compose run --rm pipeline uv run build-map israel.osm.pbf out/tel-aviv.pmtiles
```

It builds the sea from the coastline, runs Planetiler with the schema in `src/derech_agav_pipeline/map/planetiler.yml`, and checks the result. To upgrade Planetiler, change its version and checksum in the `Dockerfile`.

The map ships inside the app, at `app/src/main/assets/map/tel-aviv.pmtiles`. To update it, run the **Map** workflow from the Actions tab (it also runs on pull requests that change the map build). It builds the map from the latest extract and attaches it to the [Map build](https://github.com/stuartizon/derech-agav/releases/tag/map) pre-release. Download it from there, commit it to the app's assets in a pull request, and say in the description what changed and the new size. The pipeline's tests check the committed file.

## Label glyphs

MapLibre draws labels from pre-rendered glyphs, which ship in the app for offline use. `build-glyphs` makes them from the Rubik font in the app's resources:

```sh
docker compose run --rm pipeline uv run build-glyphs ../app/src/main/res/font/rubik_medium.ttf Rubik-Medium ../map-style/glyphs
```

Run it again if the font changes; a test checks the committed glyphs match.
