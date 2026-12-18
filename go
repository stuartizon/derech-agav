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
    echo "  download-osm         Download the OpenStreetMap extract for Israel that pipeline/raw/osm.properties pins,"
    echo "                       to pipeline/israel.osm.pbf, which git ignores"
    echo "  download-latest-osm  Download today's OpenStreetMap extract for Israel from Geofabrik instead"
    echo "  build-map            Build pipeline/out/tel-aviv.pmtiles from that extract, with the street index's"
    echo "                       English names on the streets, and check it"
    echo "  build-street-index [--previous SHAPES] [--report FILE]"
    echo "                       Add draft rows for that extract's new streets to pipeline/processed/street-index.json,"
    echo "                       from the street register and the street guide, to check by hand; with --previous,"
    echo "                       also list the streets in those street shapes no longer in the extract; with"
    echo "                       --report, write what to check to FILE (paths relative to pipeline/)"
    echo "  build-street-shapes  Build the street shapes, pipeline/out/streets.geojson, from that extract and the"
    echo "                       street index, and check them"
    echo "  validate-style       Check the map style against the MapLibre style spec (needs Node)"
    echo
    echo "Street register, from data.gov.il, in Docker:"
    echo "  fetch-street-register"
    echo "                       Fetch Tel Aviv's rows of the national street register from data.gov.il into"
    echo "                       pipeline/raw/street-register.json"
    echo
    echo "Street guide, from Wikisource, in Docker:"
    echo "  fetch-street-guide   Fetch and parse the municipal street guide into pipeline/raw/street-guide.json, and check it"
    echo "  translate-street-guide [NAME...]"
    echo "                       Translate the guide's entries, or only the named ones, into pipeline/processed/street-guide.en.json"
    echo "                       with Claude, respell their names to follow the street index's English names, and"
    echo "                       write the sentence each story opens with, then draft pointed Hebrew for its names"
    echo "                       (needs ANTHROPIC_API_KEY; costs money, and skips entries already done)"
    echo
    echo "Recordings, in Docker:"
    echo "  record-stories [--again] NAME..."
    echo "                       Record the named stories, by English or Hebrew name, with Gemini into pipeline/out/recordings/,"
    echo "                       and list them in pipeline/processed/recordings.json; with --again, record them"
    echo "                       again for a new take (needs GEMINI_API_KEY; costs money, and"
    echo "                       skips stories already recorded from the same text)"
    echo "  review-recordings BEFORE"
    echo "                       Build pipeline/out/review.html, a page for listening to the recorded stories, newest"
    echo "                       first, marking those new or re-taken since BEFORE, an earlier recordings.json relative to pipeline/"
    echo
    echo "Pictures, from Wikidata and Wikimedia Commons, in Docker:"
    echo "  find-pictures [--again] [NAME...]"
    echo "                       Find a picture for every story, or the named ones, into pipeline/out/pictures/, and list"
    echo "                       them with their credits in pipeline/processed/pictures.json; Claude picks each story's"
    echo "                       Wikidata entry; with --again, look the named stories up again (needs ANTHROPIC_API_KEY;"
    echo "                       costs money, and skips stories already looked up); a story in"
    echo "                       pipeline/processed/picture-choices.json gets the Commons file chosen there instead"
    echo "  review-pictures      Build pipeline/out/pictures.html, a page for checking the pictures and their credits"
    echo
    echo "Stories, in Docker:"
    echo "  build-stories        Build pipeline/out/stories.json, the stories file the app downloads, from the guide in"
    echo "                       English, the recordings, the pictures and the street index (CI runs it when publishing the stories)"
    echo "  build-manifest ON_R2 [--tiles SHA --street-shapes SHA]"
    echo "                       Write pipeline/out/manifest.json, which points the app to the stories file and the map"
    echo "                       on R2, after checking every recording it lists is in ON_R2, a list of the recording"
    echo "                       files on R2, relative to pipeline/. The map is the one just built if its hashes are"
    echo "                       given, else the one in out/current-manifest.json, with the map style"
    echo "                       (CI runs it on main)"
    echo
    echo "App, with Gradle:"
    echo "  app-build            Build the debug APK"
    echo "  app-check            Build, lint and run the unit tests, checking the screenshots, as CI does"
    echo "  app-install          Install the debug build on a phone connected with USB debugging"
    echo "  app-screenshots      Record screenshots of the app's screens into app/src/test/screenshots/"
}

# Runs a command in the pipeline's Python container, in pipeline/.
pipeline() {
    docker compose --progress quiet run --build --rm pipeline "$@"
}

# Runs Planetiler in its own container, in pipeline/.
planetiler() {
    docker compose --progress quiet run --rm planetiler "$@"
}

# Builds a map in five steps, each in its own container: the sea, then the city's edge, then a
# copy of the extract with the street index's English names (Python), the tiles (Planetiler),
# then the checks (Python). Paths are relative to pipeline/.
build_map() {
    local osm=$1 index=$2 out=$3
    pipeline uv run --locked build-sea "$osm" "$out/sea.geojson"
    pipeline uv run --locked build-city-edge "$osm" "$out/sea.geojson" "$out"
    pipeline uv run --locked name-streets "$osm" "$index" "$out/named.osm.pbf"
    planetiler generate-custom \
        --schema=src/derech_agav_pipeline/map/planetiler.yml \
        --osm_path="$out/named.osm.pbf" --sea_path="$out/sea.geojson" \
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

# Downloads the file that a properties file pins, with url= and sha256= lines, and checks it
# against its SHA-256.
download_pinned() {
    local properties=$1 file=$2 url sha256
    url=$(sed -n 's/^url=//p' "$properties")
    sha256=$(sed -n 's/^sha256=//p' "$properties")
    mkdir -p "$(dirname "$file")"
    curl -fsSL --retry 5 --retry-all-errors --retry-delay 15 -o "$file" "$url"
    echo "$sha256  $file" | sha256sum --check --quiet
}

lint() {
    pipeline sh -c "uv run --locked ruff check && uv run --locked ruff format --check"
}

typecheck() {
    pipeline uv run --locked pyright
}

test() {
    pipeline uv run --locked python -m tests.osm_fixture out/test/fixture.osm.pbf
    build_map out/test/fixture.osm.pbf out/test/street-index.json out/test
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
        download_pinned pipeline/raw/osm.properties pipeline/israel.osm.pbf
        ;;
    download-latest-osm)
        curl -fsSL --retry 5 --retry-all-errors --retry-delay 15 -o pipeline/israel.osm.pbf \
            https://download.geofabrik.de/asia/israel-and-palestine-latest.osm.pbf
        ;;
    build-map)
        need_osm
        build_map israel.osm.pbf processed/street-index.json out
        pipeline uv run --locked pytest map_checks
        ;;
    build-street-index)
        need_osm
        pipeline uv run --locked build-street-index israel.osm.pbf raw/street-register.json raw/street-guide.json \
            processed/street-index.json "$@"
        ;;
    build-street-shapes)
        need_osm
        pipeline uv run --locked build-street-shapes israel.osm.pbf processed/street-index.json out/streets.geojson
        pipeline uv run --locked pytest street_shapes_checks
        ;;
    fetch-street-register)
        pipeline uv run --locked fetch-street-register raw/street-register.json
        ;;
    fetch-street-guide)
        pipeline uv run --locked fetch-street-guide raw/street-guide.json "$@"
        pipeline uv run --locked pytest street_guide_checks
        ;;
    translate-street-guide)
        pipeline uv run --locked translate-street-guide raw/street-guide.json processed/street-index.json raw/street-register.json \
            processed/street-guide.en.json "$@"
        ;;
    build-stories)
        pipeline uv run --locked build-stories processed/street-guide.en.json processed/recordings.json \
            processed/pictures.json processed/street-index.json out/stories.json
        ;;
    build-manifest)
        pipeline uv run --locked build-manifest out/stories.json "$1" src/derech_agav_pipeline/map/style.json out/current-manifest.json out/manifest.json "${@:2}"
        ;;
    record-stories)
        pipeline uv run --locked record-stories processed/street-guide.en.json processed/pointed-names.json processed/recordings.json out/recordings "$@"
        ;;
    review-recordings)
        pipeline uv run --locked review-recordings processed/street-guide.en.json processed/pointed-names.json processed/recordings.json "$1" out/review.html
        ;;
    find-pictures)
        pipeline uv run --locked find-pictures processed/street-guide.en.json processed/pictures.json out/pictures \
            --choices processed/picture-choices.json "$@"
        ;;
    review-pictures)
        pipeline uv run --locked review-pictures processed/street-guide.en.json processed/pictures.json out/pictures.html
        ;;
    validate-style)
        npx --yes --package @maplibre/maplibre-gl-style-spec@26.5.1 gl-style-validate pipeline/src/derech_agav_pipeline/map/style.json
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
    *)
        usage
        exit 1
        ;;
esac
