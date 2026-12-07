import json
from pathlib import Path

import pytest

# `./go fetch-street-guide` fetches and parses the real guide here, then runs these checks on it.
BUILT_GUIDE = Path(__file__).parents[1] / "sources/raw/street-guide.json"


@pytest.fixture(scope="session")
def entries() -> list[dict]:
    """The real guide's entries, fetched from Wikisource and committed."""
    if not BUILT_GUIDE.exists():
        pytest.fail(f"{BUILT_GUIDE} is missing. Run `./go fetch-street-guide`, which fetches it.")
    return json.loads(BUILT_GUIDE.read_text())["entries"]
