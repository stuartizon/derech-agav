"""Fetch the street guide's latest revisions from Wikisource, and write it as JSON.

The guide on Wikisource is the 2005 book, so the entries for streets named since then come
from the municipality's PDF of them, after the book's.
"""

import json
import tempfile
import urllib.parse
import urllib.request
from collections.abc import Callable
from dataclasses import asdict
from pathlib import Path

from .parse import parse_page
from .since_2005 import parse_since_2005, pdf_text

# The guide has one Wikisource page per letter, named like "מדריך רחובות תל אביב יפו/א".
LETTERS = list("אבגדהוזחטיכלמנסעפצקרשת")
TITLE = "מדריך רחובות תל אביב יפו"

API = "https://he.wikisource.org/w/api.php"
SOURCE = "https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו"
# The credit the municipality asks for: "Courtesy of the Tel Aviv-Yafo Municipality".
CREDIT = "באדיבות עיריית תל־אביב-יפו"
# The municipality's PDF of the people streets have been named after since 2005, linked
# from its street guide page, https://www.tel-aviv.gov.il/Visitors/KnowTelAviv/Pages/streets.aspx,
# which gives the same terms and credit as the book.
SINCE_2005 = "https://www.tel-aviv.gov.il/Forms/רחובות משנת 2005.pdf"

# Wikimedia asks scripts to say who they are.
_USER_AGENT = "DerechAgavPipeline/0.1 (https://github.com/stuartizon/derech-agav)"

type GetJson = Callable[[str], dict]
# Gives the text of the PDF of the streets named since 2005.
type GetText = Callable[[], str]


def fetch_guide(
    out_path: Path,
    letters: list[str] = LETTERS,
    get_json: GetJson | None = None,
    get_since_2005: GetText | None = None,
) -> list[dict]:
    """Fetch the latest revision of each letter's page, parse them and write the entries.

    Each entry records the revision it came from, so a rebuild that picks up an edit on
    Wikisource shows up in the diff of the file. Then come the entries from the PDF of the
    streets named since 2005, if `get_since_2005` gives its text, with no revision. One with
    the same name as an entry in the book updates that entry in place, since the PDF is newer:
    the entry keeps its name and letter, so the streets that tell it and its translation still
    find it, and takes the PDF's text and years, with no revision.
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
    if get_since_2005:
        known = {_name_key(entry["name"]): entry for entry in entries}
        for update in parse_since_2005(get_since_2005()):
            if entry := known.get(_name_key(update.name)):
                entry.update(text=update.text, born=update.born, died=update.died, revision=None)
            else:
                entries.append(asdict(update))
    previous = json.loads(out_path.read_text()) if out_path.exists() else {}
    entries, last_id = number_entries(
        entries, previous.get("entries", []), previous.get("last_id", 0)
    )
    out_path.parent.mkdir(parents=True, exist_ok=True)
    guide = {
        "source": SOURCE,
        "since_2005": SINCE_2005,
        "credit": CREDIT,
        "last_id": last_id,
        "entries": entries,
    }
    out_path.write_text(json.dumps(guide, ensure_ascii=False, indent=2) + "\n")
    return entries


def number_entries(
    entries: list[dict], previous: list[dict], last_id: int
) -> tuple[list[dict], int]:
    """Give each entry its permanent `id`, first in its fields, and return the highest given.

    An entry keeps the ID it had in the `previous` guide: the entry with the same heading and
    text, or else the same heading, or else the same text, as when a heading is fixed. Each
    other entry gets the next number after `last_id`, the highest ever given, so an entry
    that's gone never has its ID given to another.
    """
    unmatched = list(previous)
    ids: list[int | None] = [None] * len(entries)

    def take(i: int, same: Callable[[dict], bool]) -> None:
        if ids[i] is None and (match := next((p for p in unmatched if same(p)), None)):
            ids[i] = match["id"]
            unmatched.remove(match)

    for i, entry in enumerate(entries):
        take(
            i,
            lambda p, e=entry: (
                _name_key(p["name"]) == _name_key(e["name"]) and p["text"] == e["text"]
            ),
        )
    for i, entry in enumerate(entries):
        take(i, lambda p, e=entry: _name_key(p["name"]) == _name_key(e["name"]))
    for i, entry in enumerate(entries):
        take(i, lambda p, e=entry: bool(e["text"]) and p["text"] == e["text"])
    highest = max([last_id, *(p["id"] for p in previous)])
    numbered = []
    for id, entry in zip(ids, entries, strict=True):
        if id is None:
            highest += 1
            id = highest
        numbered.append({"id": id, **{k: v for k, v in entry.items() if k != "id"}})
    return numbered, highest


def download_since_2005() -> str:
    """Download the PDF of the streets named since 2005, and give its text."""
    request = urllib.request.Request(
        urllib.parse.quote(SINCE_2005, safe=":/"), headers={"User-Agent": _USER_AGENT}
    )
    with (
        urllib.request.urlopen(request, timeout=60) as response,
        tempfile.TemporaryDirectory() as tmp,
    ):
        pdf = Path(tmp) / "since-2005.pdf"
        pdf.write_bytes(response.read())
        return pdf_text(pdf)


def _name_key(name: str) -> str:
    # The book writes "מנחם, לילי" where the PDF writes "מנחם לילי".
    return " ".join(name.replace(",", " ").split())


def _get_json(url: str) -> dict:
    request = urllib.request.Request(url, headers={"User-Agent": _USER_AGENT})
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)
