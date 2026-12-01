#!/usr/bin/env bash
# Shortcuts for working on Derech Agav. Run ./go with no arguments to list them.
# The pipeline runs in Docker (see pipeline/README.md); the app builds with Gradle.
set -euo pipefail

cd "$(dirname "$0")"

usage() {
    echo "Usage: ./go <command> [arguments]"
    echo
    echo "Pipeline, in Docker:"
    echo "  check                Lint, check formatting, type check and test, as CI does"
    echo "  lint                 Lint and check formatting"
    echo "  format               Format the code"
    echo "  typecheck            Type check"
    echo "  test [args]          Build the test map, then run the tests (arguments go to pytest)"
    echo
    echo "Map and street shapes, from OpenStreetMap, in Docker:"
    echo "  download-osm         Download the latest OpenStreetMap extract for Israel"
    echo "  build-map            Build pipeline/out/tel-aviv.pmtiles from that extract, and check it"
    echo "  build-street-shapes  Build the street shapes, pipeline/out/streets.geojson, from that extract, and check them"
    echo "  validate-style       Check map-style/style.json against the MapLibre style spec (needs Node)"
    echo
    echo "Street guide, from Wikisource, in Docker:"
    echo "  fetch-street-guide   Fetch and parse the municipal street guide into pipeline/sources/street-guide.json, and check it"
    echo "  translate-street-guide [NAME...]"
    echo "                       Translate the guide's entries, or only the named ones, into pipeline/sources/street-guide.en.json"
    echo "                       with Claude (needs ANTHROPIC_API_KEY; costs money, and skips entries already translated)"
    echo "  match-streets        Match the guide's entries to the street shapes the app pins, into"
    echo "                       pipeline/sources/street-matches.json, keeping the rows checked by hand"
    echo
    echo "App, with Gradle:"
    echo "  app-build            Build the debug APK"
    echo "  app-check            Build, lint and run the unit tests, checking the screenshots, as CI does"
    echo "  app-install          Install the debug build on a phone connected with USB debugging"
    echo "  app-screenshots      Record screenshots of the app's screens into app/src/test/screenshots/"
    echo
    echo "Whole repo:"
    echo "  check-references     Check that code and its comments name no issue or decision record numbers, as CI does"
}

# Runs a command in the pipeline's Python container, in pipeline/.
pipeline() {
    docker compose --progress quiet run --build --rm pipeline "$@"
}

# Runs Planetiler in its own container, in pipeline/.
planetiler() {
    docker compose --progress quiet run --rm planetiler "$@"
}

# Builds a map in four steps, each in its own container: the sea, then the city's edge
# (Python), the tiles (Planetiler), then the checks (Python). Paths are relative to pipeline/.
build_map() {
    local osm=$1 out=$2
    pipeline uv run --locked build-sea "$osm" "$out/sea.geojson"
    pipeline uv run --locked build-city-edge "$osm" "$out/sea.geojson" "$out"
    planetiler generate-custom \
        --schema=src/derech_agav_pipeline/map/planetiler.yml \
        --osm_path="$osm" --sea_path="$out/sea.geojson" \
        --outside_city_path="$out/outside-city.geojson" --city_limit_path="$out/city-limit.geojson" \
        --output="$out/tel-aviv.pmtiles" --tmpdir="$out/planetiler" --force
    pipeline uv run --locked check-map "$out/tel-aviv.pmtiles"
}

need_osm() {
    if [ ! -f pipeline/israel.osm.pbf ]; then
        echo "error: pipeline/israel.osm.pbf not found. Run ./go download-osm first." >&2
        exit 1
    fi
}

# Downloads the street shapes that app/street-shapes.properties pins to pipeline/out/, and
# checks them against its SHA-256.
download_pinned_street_shapes() {
    local url sha256
    url=$(sed -n 's/^url=//p' app/street-shapes.properties)
    sha256=$(sed -n 's/^sha256=//p' app/street-shapes.properties)
    mkdir -p pipeline/out
    curl -fsSL --retry 5 --retry-all-errors --retry-delay 15 -o pipeline/out/pinned-streets.geojson "$url"
    echo "$sha256  pipeline/out/pinned-streets.geojson" | sha256sum --check --quiet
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
        need_osm
        build_map israel.osm.pbf out
        pipeline uv run --locked pytest map_checks
        ;;
    build-street-shapes)
        need_osm
        pipeline uv run --locked build-street-shapes israel.osm.pbf out/streets.geojson
        pipeline uv run --locked pytest street_shapes_checks
        ;;
    fetch-street-guide)
        pipeline uv run --locked fetch-street-guide sources/street-guide.json
        pipeline uv run --locked pytest street_guide_checks
        ;;
    translate-street-guide)
        pipeline uv run --locked translate-street-guide sources/street-guide.json sources/street-guide.en.json "$@"
        ;;
    match-streets)
        download_pinned_street_shapes
        pipeline uv run --locked match-streets out/pinned-streets.geojson sources/street-guide.json sources/street-matches.json
        ;;
    validate-style)
        npx --yes --package @maplibre/maplibre-gl-style-spec@26.5.1 gl-style-validate map-style/style.json
        ;;
    app-build)
        (cd app && ./gradlew assembleDebug)
        ;;
    app-check)
        (cd app && ./gradlew assembleDebug lintDebug verifyRoborazziDebug)
        ;;
    app-install)
        (cd app && ./gradlew installDebug)
        ;;
    app-screenshots)
        (cd app && ./gradlew recordRoborazziDebug)
        ;;
    check-references)
        # Issue and decision record numbers in code go stale, so they belong in pull requests and
        # the docs. Matches the decision records' short name, an issue number after a hash (not a
        # colour such as #1D5FA8) or after "issue", outside Markdown.
        if git grep -nIE '\bADRs?\b|(^|[^&A-Za-z0-9])#[0-9]{1,4}\b|\b[Ii]ssues? #?[0-9]' -- \
            app pipeline map-style schema go docker-compose.yml .github \
            ':!*.md' ':!*.json' ':!*.geojson' ':!*.gpx'; then
            echo "error: code or comments above name an issue or decision record. Put it in the pull request instead." >&2
            exit 1
        fi
        ;;
    *)
        usage
        exit 1
        ;;
esac
