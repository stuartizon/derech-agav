from pathlib import Path

import pytest

# `./go build-map` builds the real map here from the OpenStreetMap extract, then runs these
# checks on it before the Map workflow publishes it.
BUILT_MAP = Path(__file__).parents[1] / "out/tel-aviv.pmtiles"


@pytest.fixture(scope="session")
def built_map() -> Path:
    """The real map, built from the OpenStreetMap extract."""
    if not BUILT_MAP.exists():
        pytest.fail(f"{BUILT_MAP} is missing. Run `./go build-map`, which builds and checks it.")
    return BUILT_MAP
