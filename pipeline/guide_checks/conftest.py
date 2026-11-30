import json
from pathlib import Path

import pytest

# `./go build-guide` fetches and parses the real guide here. It's committed, so these checks
# run with the tests on every change.
BUILT_GUIDE = Path(__file__).parents[1] / "sources/guide.json"


@pytest.fixture(scope="session")
def entries() -> list[dict]:
    """The real guide's entries, fetched from Wikisource and committed."""
    if not BUILT_GUIDE.exists():
        pytest.fail(f"{BUILT_GUIDE} is missing. Run `./go build-guide`, which builds it.")
    return json.loads(BUILT_GUIDE.read_text())["entries"]
