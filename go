#!/usr/bin/env bash
# Shortcuts for working on Derech Agav. Run ./go with no arguments to list them.
# The pipeline runs in Docker (see pipeline/README.md); the app builds with Gradle.
set -euo pipefail

cd "$(dirname "$0")"

usage() {
    echo "Usage: ./go <command> [arguments]"
    echo
    echo "Pipeline, in Docker:"
    echo "  check            Lint, check formatting, type check and test, as CI does"
    echo "  lint             Lint and check formatting"
    echo "  format           Format the code"
    echo "  typecheck        Type check"
    echo "  test [args]      Build the test map, then run the tests (arguments go to pytest)"
    echo
    echo "Map, in Docker:"
    echo "  download-osm     Download the latest OpenStreetMap extract for Israel"
    echo "  build-map        Build pipeline/out/tel-aviv.pmtiles from that extract, and check it"
    echo
    echo "App, with Gradle:"
    echo "  download-map     Download the map that app/map.properties pins (the app-* commands do this too)"
    echo "  app-build        Build the debug APK"
    echo "  app-check        Build, lint and run the unit tests, as CI does"
    echo "  app-install      Install the debug build on a phone connected with USB debugging"
}

# Runs a command in the pipeline's Python container, in pipeline/.
# The map the app bundles, pinned in app/map.properties and downloaded rather than committed.
MAP_FILE=app/downloads/map/tel-aviv.pmtiles
pinned() { sed -n "s/^$1=//p" app/map.properties; }
sha256_of() { shasum -a 256 "$1" | cut -d' ' -f1; }

download_map() {
    local sha256
    sha256=$(pinned sha256)
    if [ -f "$MAP_FILE" ] && [ "$(sha256_of "$MAP_FILE")" = "$sha256" ]; then
        return
    fi
    mkdir -p "$(dirname "$MAP_FILE")"
    curl -fsSL --retry 3 -o "$MAP_FILE.part" "$(pinned url)"
    if [ "$(sha256_of "$MAP_FILE.part")" != "$sha256" ]; then
        rm "$MAP_FILE.part"
        echo "error: the map at $(pinned url) doesn't match the SHA-256 in app/map.properties" >&2
        exit 1
    fi
    mv "$MAP_FILE.part" "$MAP_FILE"
}

pipeline() {
    docker compose --progress quiet run --build --rm pipeline "$@"
}

# Runs Planetiler in its own container, in pipeline/.
planetiler() {
    docker compose --progress quiet run --rm planetiler "$@"
}

# Builds a map in three steps, each in its own container: the sea (Python),
# the tiles (Planetiler), then the checks (Python). Paths are relative to pipeline/.
build_map() {
    local osm=$1 out=$2
    pipeline uv run --locked build-sea "$osm" "$out/sea.geojson"
    planetiler generate-custom \
        --schema=src/derech_agav_pipeline/map/planetiler.yml \
        --osm_path="$osm" --sea_path="$out/sea.geojson" \
        --output="$out/tel-aviv.pmtiles" --tmpdir="$out/planetiler" --force
    pipeline uv run --locked check-map "$out/tel-aviv.pmtiles"
}

lint() {
    pipeline sh -c "uv run --locked ruff check && uv run --locked ruff format --check"
}

typecheck() {
    pipeline uv run --locked pyright
}

test() {
    pipeline uv run --locked python -m tests.osm_fixture out/test/fixture.osm.pbf
    build_map out/test/fixture.osm.pbf out/test
    pipeline uv run --locked pytest "$@"
}

command=${1:-}
shift || true

case "$command" in
    check)
        lint
        typecheck
        test
        ;;
    lint)
        lint
        ;;
    format)
        pipeline uv run --locked ruff format
        ;;
    typecheck)
        typecheck
        ;;
    test)
        test "$@"
        ;;
    download-osm)
        curl -fsSL --retry 5 --retry-all-errors --retry-delay 15 -o pipeline/israel.osm.pbf \
            https://download.geofabrik.de/asia/israel-and-palestine-latest.osm.pbf
        ;;
    build-map)
        if [ ! -f pipeline/israel.osm.pbf ]; then
            echo "error: pipeline/israel.osm.pbf not found. Run ./go download-osm first." >&2
            exit 1
        fi
        build_map israel.osm.pbf out
        pipeline uv run --locked pytest map_checks
        ;;
    download-map)
        download_map
        ;;
    app-build)
        download_map
        (cd app && ./gradlew assembleDebug)
        ;;
    app-check)
        download_map
        (cd app && ./gradlew assembleDebug lintDebug testDebugUnitTest)
        ;;
    app-install)
        download_map
        (cd app && ./gradlew installDebug)
        ;;
    *)
        usage
        exit 1
        ;;
esac
