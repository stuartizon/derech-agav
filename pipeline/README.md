# Pipeline

The offline content pipeline, in Python ([ADR 0013](../docs/adr/0013-build-the-content-pipeline-in-python.md)). It runs in CI ([ADR 0019](../docs/adr/0019-build-and-publish-content-in-ci.md)), and can be run locally while developing.

It runs in Docker, so the only things to install are [Docker](https://docs.docker.com/get-docker/) and [just](https://just.systems). `Dockerfile` pins the Python environment: Python, [uv](https://docs.astral.sh/uv/) and the locked dependencies. Planetiler runs in its own container, from its official image pinned in `docker-compose.yml` at the root of the repo. Both mount the repo, and the `justfile` wraps the commands. CI runs the same recipes. From anywhere in the repo:

```sh
just pipeline-image      # build the image, after changing the Dockerfile or dependencies
just check               # lint, check formatting, type check and test, as CI does
just format              # format the code
just test -k sea         # run some tests; arguments go to pytest
```

`just test` first builds a small test map from the hand-made extract in `tests/osm_fixture.py`, through the same three steps, and the tests check it. Running pytest on its own needs that map, so use `just test`.

For anything else, `docker compose run --rm pipeline <command>` runs it in the image. They run in `pipeline/`, so paths are relative to it.

## The map

`build-map` builds the offline Tel Aviv map, `tel-aviv.pmtiles`, from an OpenStreetMap extract with [Planetiler](https://github.com/onthegomap/planetiler) ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)):

```sh
just download-osm        # the latest Geofabrik extract for Israel, to pipeline/israel.osm.pbf
just build-map           # writes pipeline/out/tel-aviv.pmtiles
```

`just build-map` runs three steps, each in its own container: `build-sea` (Python) builds the sea from the coastline, Planetiler builds the tiles with the schema in `src/derech_agav_pipeline/map/planetiler.yml`, which also sets the map's bounds and zooms, and `check-map` (Python) checks the result. They share files through the mounted repo. To upgrade Planetiler, change its image version and digest in `docker-compose.yml`.

The map ships inside the app, at `app/src/main/assets/map/tel-aviv.pmtiles`. To update it, run the **Map** workflow from the Actions tab (it also runs on pull requests that change the map build). It builds the map from the latest extract and attaches it to the [Map build](https://github.com/stuartizon/derech-agav/releases/tag/map) pre-release. Download it from there, commit it to the app's assets in a pull request, and say in the description what changed and the new size. The pipeline's tests check the committed file.

## Label glyphs

MapLibre draws labels from pre-rendered glyphs, which ship in the app for offline use. `build-glyphs` makes them from the Rubik font in the app's resources:

```sh
just build-glyphs
```

Run it again if the font changes; a test checks the committed glyphs match.
