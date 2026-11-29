# Pipeline

The offline content pipeline, in Python ([ADR 0013](../docs/adr/0013-build-the-content-pipeline-in-python.md)). It runs in CI ([ADR 0019](../docs/adr/0019-build-and-publish-content-in-ci.md)), and can be run locally while developing.

It runs in Docker, so the only thing to install is [Docker](https://docs.docker.com/get-docker/). `Dockerfile` pins the Python environment: Python, [uv](https://docs.astral.sh/uv/) and the locked dependencies. Planetiler runs in its own container, from its official image pinned in `docker-compose.yml` at the root of the repo. Both mount the repo, and `./go` at the root of the repo wraps the commands. CI runs the same commands. From the root of the repo:

```sh
./go check               # lint, check formatting, type check and test, as CI does
./go format              # format the code
./go test -k sea         # run some tests; arguments go to pytest
```

`./go test` first builds a small test map from the hand-made extract in `tests/osm_fixture.py`, through the same three steps, and the tests check it. Running pytest on its own needs that map, so use `./go test`. Each command rebuilds the Python image first if its Dockerfile or dependencies changed.

For anything else, `docker compose run --rm pipeline <command>` runs it in the image. They run in `pipeline/`, so paths are relative to it.

## The map

`build-map` builds the offline Tel Aviv map, `tel-aviv.pmtiles`, from an OpenStreetMap extract with [Planetiler](https://github.com/onthegomap/planetiler) ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)):

```sh
./go download-osm        # the latest Geofabrik extract for Israel, to pipeline/israel.osm.pbf
./go build-map           # writes pipeline/out/tel-aviv.pmtiles
```

`./go build-map` runs three steps, each in its own container: `build-sea` (Python) builds the sea from the coastline, Planetiler builds the tiles with the schema in `src/derech_agav_pipeline/map/planetiler.yml`, which also sets the map's bounds and zooms, and `check-map` (Python) checks the result. They share files through the mounted repo. To upgrade Planetiler, change its image version and digest in `docker-compose.yml`.

The map ships inside the app, at `app/src/main/assets/map/tel-aviv.pmtiles`. To update it, run the **Map** workflow from the Actions tab (it also runs on pull requests that change the map build). It builds the map from the latest extract and attaches it to the [Map build](https://github.com/stuartizon/derech-agav/releases/tag/map) pre-release. Download it from there, commit it to the app's assets in a pull request, and say in the description what changed and the new size. The pipeline's tests check the committed file.

## Label glyphs

MapLibre draws labels from pre-rendered glyphs, which ship in the app for offline use. `build-glyphs` makes them from the Rubik font in the app's resources:

```sh
./go build-glyphs
```

Run it again if the font changes; a test checks the committed glyphs match.
