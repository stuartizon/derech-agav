import json
from pathlib import Path

import pytest

# `./go build-street-shapes` builds the real street shapes here from the OpenStreetMap extract, then
# runs these checks on them before the Pipeline workflow publishes them.
BUILT_STREETS = Path(__file__).parents[1] / "out/streets.geojson"


@pytest.fixture(scope="session")
def built_streets() -> Path:
    """The real street shapes file, built from the OpenStreetMap extract."""
    if not BUILT_STREETS.exists():
        pytest.fail(f"{BUILT_STREETS} is missing. Run `./go build-street-shapes`, which builds it.")
    return BUILT_STREETS


@pytest.fixture(scope="session")
def features(built_streets: Path) -> list[dict]:
    """The street shapes file's features."""
    return json.loads(built_streets.read_text())["features"]
