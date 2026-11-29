from pathlib import Path

import pytest

# `./go test` builds this from the fixture extract in tests/osm_fixture.py, through the
# same sea, Planetiler and check steps as the real map, before running the tests.
FIXTURE_MAP = Path(__file__).parents[1] / "out/test/tel-aviv.pmtiles"


@pytest.fixture(scope="session")
def fixture_map() -> Path:
    """The map built from the fixture extract."""
    if not FIXTURE_MAP.exists():
        pytest.fail(f"{FIXTURE_MAP} is missing. Run the tests with `./go test`, which builds it.")
    return FIXTURE_MAP
