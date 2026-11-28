# Shortcuts for working on Derech Agav. Run `just` to list them.
# The pipeline runs in Docker (see pipeline/README.md); the app builds with Gradle.

pipeline := "docker compose run --rm pipeline"

[private]
default:
    @just --list

# --- Pipeline, in Docker ---

# Build the pipeline's Docker image, after changing its Dockerfile or dependencies
[group('pipeline')]
pipeline-image:
    docker compose build pipeline

# Lint, format-check, type-check and test the pipeline, as CI does
[group('pipeline')]
check: lint typecheck test

# Lint the pipeline and check its formatting
[group('pipeline')]
lint:
    {{pipeline}} sh -c "uv run --locked ruff check && uv run --locked ruff format --check"

# Format the pipeline's code
[group('pipeline')]
format:
    {{pipeline}} uv run --locked ruff format

# Type-check the pipeline
[group('pipeline')]
typecheck:
    {{pipeline}} uv run --locked pyright

# Run the pipeline's tests, passing any arguments on to pytest
[group('pipeline')]
test *args: test-map
    {{pipeline}} uv run --locked pytest {{args}}

# Build the test map from the hand-made extract in tests/osm_fixture.py
[group('pipeline')]
test-map:
    {{pipeline}} uv run --locked python -m tests.osm_fixture out/test/fixture.osm.pbf
    @just _map out/test/fixture.osm.pbf out/test

# Download the latest OpenStreetMap extract for Israel, which the map is built from
[group('map')]
download-osm:
    curl -fsSL --retry 5 --retry-all-errors --retry-delay 15 -o pipeline/israel.osm.pbf https://download.geofabrik.de/asia/israel-and-palestine-latest.osm.pbf

# Build the Tel Aviv map into pipeline/out/tel-aviv.pmtiles
[group('map')]
build-map: (_map "israel.osm.pbf" "out")

# Build a map in three steps, each in its own container: the sea (Python), the tiles (Planetiler), then check them (Python).
# Paths are relative to pipeline/.
[private]
_map osm out:
    {{pipeline}} uv run --locked build-sea {{osm}} {{out}}/sea.geojson
    docker compose run --rm planetiler generate-custom \
        --schema=src/derech_agav_pipeline/map/planetiler.yml \
        --osm_path={{osm}} --sea_path={{out}}/sea.geojson \
        --output={{out}}/tel-aviv.pmtiles --tmpdir={{out}}/planetiler --force
    {{pipeline}} uv run --locked check-map {{out}}/tel-aviv.pmtiles

# Rebuild the map's label glyphs from the Rubik font, after changing the font or glyphs.py
[group('map')]
build-glyphs:
    {{pipeline}} uv run --locked build-glyphs ../app/src/main/res/font/rubik_medium.ttf Rubik-Medium ../map-style/glyphs

# Check the map style against the MapLibre style spec (needs Node)
[group('map')]
validate-style:
    npx --yes --package @maplibre/maplibre-gl-style-spec@26.5.1 gl-style-validate map-style/style.json

# --- App, with Gradle ---

# Build the debug APK
[group('app')]
app-build:
    cd app && ./gradlew assembleDebug

# Build, lint and run the app's unit tests, as CI does
[group('app')]
app-check:
    cd app && ./gradlew assembleDebug lintDebug testDebugUnitTest

# Install the debug build on a phone connected with USB debugging
[group('app')]
app-install:
    cd app && ./gradlew installDebug
