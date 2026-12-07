"""Match the street guide's entries to the street shapes, by Hebrew name.

The street shapes come from OpenStreetMap and the guide from the municipality, and they
write the same name differently: "שדרות רוטשילד" in one is "רוטשילד, בנימין אדמונד דה,
הברון" in the other. So names are compared as sets of words, with spelling marks,
punctuation, street types and titles set aside. A street matches an entry when:

1. their words are the same ("same name"), or else
2. only one entry is similar: its words, or one of its other names', are the same when
   spelled without ו and י, or the street's words are some of the entry's, as in "ריינס"
   and "ריינס, יצחק יעקב" ("similar name").

Anything else is left for a person (or Claude) to check by hand. A checked row is kept as it
is on later runs, so hand fixes stick.
"""

import json
import re
import unicodedata
from pathlib import Path
from typing import NamedTuple

from ..streets_file import read_rows, write_rows

# Hebrew points and cantillation marks, as in "אַבּוּדַרהם".
_POINTS = re.compile("[֑-ׇ]")
# What separates words in a name, besides spaces. Quotes stay, inside a word, since they mark
# an abbreviation like ד"ר or ז'בוטינסקי.
_SEPARATORS = re.compile(r"[\s,.;:()\[\]\-–—־/]+")

# Words that say what kind of street it is, often abbreviated: "שד'" is "שדרות".
STREET_TYPES = frozenset(
    {
        "רחוב",
        "רח",
        "שדרות",
        "שדרה",
        "שדרת",
        "שד",
        "סמטת",
        "סמטה",
        "סמ",
        "כיכר",
        "ככר",
        "שביל",
        "דרך",
        "מבוא",
        "משעול",
        "נתיב",
        "רציף",
        "כביש",
        "טיילת",
    }
)

# Titles that one source gives a person and the other often doesn't.
TITLES = frozenset(
    {
        "הרב",
        "רב",
        "רבי",
        "ר",
        "דר",
        'ד"ר',
        "פרופ",
        "פרופסור",
        "השופט",
        "המלך",
        "הברון",
        'האדמו"ר',
        "רבנו",
        "רבינו",
        "לורד",
        "סר",
        "אלוף",
        "האלוף",
    }
)


def words(name: str) -> frozenset[str]:
    """The words of a name that say who or what it is, without street types or titles."""
    name = _POINTS.sub("", unicodedata.normalize("NFC", name))
    # Hebrew geresh and gershayim, and other apostrophes, as ASCII quotes.
    name = name.translate(str.maketrans({"׳": "'", "״": '"', "`": "'", "’": "'", "“": '"'}))
    every = {word.strip("'\"") for word in _SEPARATORS.split(name)} - {""}
    # A name that is only a title or a street type, like "אלוף", keeps it.
    return frozenset(every - STREET_TYPES - TITLES or every)


def _plain(word: str) -> str:
    """A word spelled without ו and י after its first letter, as either source may spell it."""
    return word[0] + re.sub("[וי]", "", word[1:])


def _plain_words(name: str) -> frozenset[str]:
    return frozenset(_plain(word) for word in words(name))


def match_streets(streets: list[str], entries: list[dict], checked: list[dict]) -> list[dict]:
    """Match each street to an entry, keeping the rows already checked by hand.

    Returns one row per street, in the order given: the street, its entry's name or None,
    and how it matched: "same name", "similar name", "checked" or "none".
    """
    # Entries with a story, by name. A name two entries share can't say which is meant.
    told: dict[str, int] = {}
    for entry in entries:
        if entry["text"]:
            told[entry["name"]] = told.get(entry["name"], 0) + 1
    unique = {name for name, count in told.items() if count == 1}

    # Every name an entry goes by, with the entry it leads to. A pointer leads to the entry
    # it points to.
    names: list[_Name] = []
    for entry in entries:
        target = entry["name"] if entry["text"] else entry["see"]
        if target in unique:
            names.append(_Name(words(entry["name"]), _plain_words(entry["name"]), target, True))
            # The guide's other names are less sure: some are notes, like "רחוב אלנבי".
            for name in entry["other_names"]:
                if not name.startswith("רחוב"):
                    names.append(_Name(words(name), _plain_words(name), target, False))

    by_street = {row["street"]: row for row in checked if row["match"] == "checked"}
    rows = []
    for street in streets:
        if street in by_street:
            rows.append(by_street[street])
            continue
        entry, how = _match(street, names)
        rows.append({"street": street, "entry": entry, "match": how})
    return rows


class _Name(NamedTuple):
    """A name an entry goes by, as words, and the entry it leads to."""

    words: frozenset[str]
    plain_words: frozenset[str]
    entry: str
    main: bool


def _match(street: str, names: list[_Name]) -> tuple[str | None, str]:
    street_words = words(street)
    if not street_words:
        return None, "none"
    same = {name.entry for name in names if name.main and name.words == street_words}
    if len(same) == 1:
        return same.pop(), "same name"
    if same:
        return None, "none"

    plain = _plain_words(street)
    similar = {
        name.entry
        for name in names
        if name.plain_words == plain
        or name.main
        and (street_words <= name.words or plain <= name.plain_words)
    }
    if len(similar) == 1:
        return similar.pop(), "similar name"
    return None, "none"


def write_matches(shapes_path: Path, guide_path: Path, streets_path: Path) -> list[dict]:
    """Match the streets in a street shapes file to the guide, in the streets file.

    Rows checked by hand are kept. Every street needs a row, with its ID, already.
    Returns the matches, as `match_streets` does.
    """
    features = json.loads(shapes_path.read_text())["features"]
    streets = sorted(feature["properties"]["name"] for feature in features)
    entries = json.loads(guide_path.read_text())["entries"]
    rows = {row["street"]: row for row in read_rows(streets_path)}
    missing = [street for street in streets if street not in rows]
    if missing:
        raise ValueError(f"These streets have no ID yet, so run assign-street-ids: {missing}")
    checked = [
        {
            "street": row["street"],
            "entry": row["guide_entry"],
            "match": row["guide_entry_matched_by"],
        }
        for row in rows.values()
    ]
    matches = match_streets(streets, entries, checked)
    for match in matches:
        rows[match["street"]].update(
            guide_entry=match["entry"], guide_entry_matched_by=match["match"]
        )
    write_rows(streets_path, list(rows.values()))
    return matches
