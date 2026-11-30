"""Fetch the street guide's latest revisions from Wikisource, and write it as JSON."""

import json
import urllib.parse
import urllib.request
from collections.abc import Callable
from dataclasses import asdict
from pathlib import Path

from .parse import parse_page

# The guide has one Wikisource page per letter, named like "מדריך רחובות תל אביב יפו/א".
LETTERS = list("אבגדהוזחטיכלמנסעפצקרשת")
TITLE = "מדריך רחובות תל אביב יפו"

API = "https://he.wikisource.org/w/api.php"
SOURCE = "https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו"
# The credit the municipality asks for: "Courtesy of the Tel Aviv-Yafo Municipality".
CREDIT = "באדיבות עיריית תל־אביב-יפו"

# Wikimedia asks scripts to say who they are.
_USER_AGENT = "DerechAgavPipeline/0.1 (https://github.com/stuartizon/derech-agav)"

type GetJson = Callable[[str], dict]


def fetch_guide(
    out_path: Path,
    letters: list[str] = LETTERS,
    get_json: GetJson | None = None,
) -> list[dict]:
    """Fetch the latest revision of each letter's page, parse them and write the entries.

    Each entry records the revision it came from, so a rebuild that picks up an edit on
    Wikisource shows up in the diff of the file.
    """
    get_json = get_json or _get_json
    query = {
        "action": "query",
        "prop": "revisions",
        "titles": "|".join(f"{TITLE}/{letter}" for letter in letters),
        "rvprop": "ids|content",
        "rvslots": "main",
        "format": "json",
        "formatversion": "2",
    }
    response = get_json(f"{API}?{urllib.parse.urlencode(query)}")
    pages = {
        page["title"]: page["revisions"][0]
        for page in response["query"]["pages"]
        if page.get("revisions")
    }
    missing = [letter for letter in letters if f"{TITLE}/{letter}" not in pages]
    if missing:
        raise ValueError(f"Wikisource didn't return the pages for {', '.join(missing)}")

    entries = [
        asdict(entry)
        for letter in letters
        for revision in [pages[f"{TITLE}/{letter}"]]
        for entry in parse_page(revision["slots"]["main"]["content"], letter, revision["revid"])
    ]
    out_path.parent.mkdir(parents=True, exist_ok=True)
    guide = {"source": SOURCE, "credit": CREDIT, "entries": entries}
    out_path.write_text(json.dumps(guide, ensure_ascii=False, indent=2) + "\n")
    return entries


def _get_json(url: str) -> dict:
    request = urllib.request.Request(url, headers={"User-Agent": _USER_AGENT})
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)
