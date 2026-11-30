"""Fetch the street guide from Wikisource at pinned revisions, and write it as JSON."""

import json
import urllib.parse
import urllib.request
from collections.abc import Callable
from dataclasses import asdict
from pathlib import Path

from .parse import parse_page

# The guide's page for each letter, pinned to a revision so the text only changes when we
# bump a pin on purpose. To see what changed, compare revisions on the page's history tab.
REVISIONS = {
    "א": 2850621,
    "ב": 2816652,
    "ג": 2830454,
    "ד": 1443474,
    "ה": 900011,
    "ו": 677739,
    "ז": 677740,
    "ח": 862592,
    "ט": 912609,
    "י": 931921,
    "כ": 678779,
    "ל": 2899164,
    "מ": 906373,
    "נ": 707920,
    "ס": 2850631,
    "ע": 927455,
    "פ": 685712,
    "צ": 685752,
    "ק": 884571,
    "ר": 708399,
    "ש": 1067759,
    "ת": 707410,
}

API = "https://he.wikisource.org/w/api.php"
SOURCE = "https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו"
# The credit the municipality asks for: "Courtesy of the Tel Aviv-Yafo Municipality".
CREDIT = "באדיבות עיריית תל־אביב-יפו"

# Wikimedia asks scripts to say who they are.
_USER_AGENT = "DerechAgavPipeline/0.1 (https://github.com/stuartizon/derech-agav)"

type GetJson = Callable[[str], dict]


def fetch_guide(
    out_path: Path,
    revisions: dict[str, int] = REVISIONS,
    get_json: GetJson | None = None,
) -> list[dict]:
    """Fetch the pinned revision of each letter's page, parse them and write the entries."""
    get_json = get_json or _get_json
    query = {
        "action": "query",
        "prop": "revisions",
        "revids": "|".join(str(r) for r in revisions.values()),
        "rvprop": "ids|content",
        "rvslots": "main",
        "format": "json",
        "formatversion": "2",
    }
    response = get_json(f"{API}?{urllib.parse.urlencode(query)}")
    texts = {
        revision["revid"]: revision["slots"]["main"]["content"]
        for page in response["query"]["pages"]
        for revision in page.get("revisions", [])
    }
    missing = [letter for letter, revision in revisions.items() if revision not in texts]
    if missing:
        raise ValueError(f"Wikisource didn't return the pinned pages for {', '.join(missing)}")

    entries = [
        asdict(entry)
        for letter, revision in revisions.items()
        for entry in parse_page(texts[revision], letter, revision)
    ]
    out_path.parent.mkdir(parents=True, exist_ok=True)
    guide = {"source": SOURCE, "credit": CREDIT, "entries": entries}
    out_path.write_text(json.dumps(guide, ensure_ascii=False, indent=2) + "\n")
    return entries


def _get_json(url: str) -> dict:
    request = urllib.request.Request(url, headers={"User-Agent": _USER_AGENT})
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)
