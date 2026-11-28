# Pipeline

The offline content pipeline, in Python ([ADR 0013](../docs/adr/0013-build-the-content-pipeline-in-python.md)). It runs in CI ([ADR 0019](../docs/adr/0019-build-and-publish-content-in-ci.md)), and can be run locally while developing.

It needs [uv](https://docs.astral.sh/uv/) and, to build the map, Java 21 or later.

```sh
uv sync                  # install dependencies
uv run ruff check        # lint
uv run ruff format       # format
uv run pyright           # type check
uv run pytest            # run tests
```

## The map

`build-map` builds the offline Tel Aviv map, `tel-aviv.pmtiles`, from an OpenStreetMap extract with [Planetiler](https://github.com/onthegomap/planetiler) ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)):

```sh
curl -LO https://download.geofabrik.de/asia/israel-and-palestine-latest.osm.pbf
uv run build-map israel-and-palestine-latest.osm.pbf out/tel-aviv.pmtiles
```

It downloads a pinned Planetiler release the first time, builds the sea from the coastline, runs Planetiler with the schema in `src/derech_agav_pipeline/map/planetiler.yml`, and checks the result.

The map ships inside the app, at `app/src/main/assets/map/tel-aviv.pmtiles`. To update it, run the **Map** workflow from the Actions tab (it also runs on pull requests that change the map build). It builds the map from the latest extract and attaches it to the [Map build](https://github.com/stuartizon/derech-agav/releases/tag/map) pre-release. Download it from there, commit it to the app's assets in a pull request, and say in the description what changed and the new size. The pipeline's tests check the committed file.

## Label glyphs

MapLibre draws labels from pre-rendered glyphs, which ship in the app for offline use. `build-glyphs` makes them from the Rubik font in the app's resources:

```sh
uv run build-glyphs ../app/src/main/res/font/rubik_medium.ttf Rubik-Medium ../map-style/glyphs
```

Run it again if the font changes; a test checks the committed glyphs match.
