"""Give each street a permanent ID, from the national street register.

The app saves the streets you've walked by ID, so a street's ID must never change.
OpenStreetMap has no ID for a street, only for its ways, which are split and merged all the
time. The Population and Immigration Authority's street register gives every street in Israel
a code, so a street's ID is its code there. The register also lists other names for each
street, such as old spellings, and the number a street had before it was named.

A street in the street shapes gets a code when its name is:

1. an official or other name in the register ("same name"), or else
2. the same once spelling marks, punctuation, word order, titles, and ו and י are set aside,
   and then street types too, as long as only one code fits ("similar name").

Anything else gets an ID of our own, from FIRST_OWN_ID up, so it can't clash with a code.

Streets that share a code share the ID only if they touch, or nearly (within 100 m), so that
they're really one street in pieces, like ז'בוטינסקי and שביל ז'בוטינסקי. Walking one of two
separate places with one name shouldn't color in the other, so the others get IDs of their own.

Rows already in the ID register are never changed or removed, so an ID never changes meaning.
Rows can be fixed by hand before they're first published.
"""

import json
import re
import unicodedata
from collections.abc import Callable, Mapping
from pathlib import Path

from shapely.geometry import shape
from shapely.geometry.base import BaseGeometry

from ..streets_file import read_rows, write_rows

# IDs of our own start here. The register's codes for Tel Aviv-Yafo are all below 10,000.
FIRST_OWN_ID = 100_000

# Streets this close, in degrees (about 100 m), touch. Pieces of one street in OpenStreetMap
# often stop short of each other, at a junction, a square or a gap in the mapping.
_TOUCHING = 0.001

# Hebrew points and cantillation marks, as in "אַבּוּדַרהם".
_POINTS = re.compile("[֑-ׇ]")
# Quote marks, which mark abbreviations like ד"ר and sounds like ז'. Spelled with or without.
_QUOTES = re.compile("['\"`׳״’“”]")
_SEPARATORS = re.compile(r"[\s,.;:()\[\]\-–—־/]+")

# Street types, often abbreviated, as one word each. Words for "street" are left out.
_STREET_TYPES = {
    "רחוב": "",
    "רח": "",
    "שדרות": "שד",
    "שדרה": "שד",
    "שדרת": "שד",
    "שד": "שד",
    "סמטת": "סמ",
    "סמטה": "סמ",
    "סימטת": "סמ",
    "סמ": "סמ",
    "כיכר": "ככר",
    "ככר": "ככר",
    "שביל": "שביל",
    "משעול": "משעול",
    "מבוא": "מבוא",
    "רציף": "רציף",
    "טיילת": "טיילת",
    "דרך": "דרך",
    "גשר": "גשר",
}

_TYPE_WORDS = frozenset(_STREET_TYPES.values())

# Titles that one source gives a person and the other often doesn't.
_TITLES = frozenset(
    {"הרב", "רב", "רבי", "ר", "דר", "פרופ", "פרופסור", "השופט", "אלוף", "האלוף", "רבנו", "רבינו"}
)


def _clean(name: str) -> str:
    """A name in one Unicode form, without points or quote marks, spaced evenly."""
    name = _QUOTES.sub("", _POINTS.sub("", unicodedata.normalize("NFC", name)))
    return " ".join(name.split())


def _words(name: str) -> list[str]:
    """A name's words, with street types written one way."""
    every = (_STREET_TYPES.get(word, word) for word in _SEPARATORS.split(_clean(name)))
    return [word for word in every if word]


def _plain(word: str) -> str:
    """A word spelled without ו and י after its first letter, as either source may spell it."""
    return word[0] + re.sub("[וי]", "", word[1:])


def _without_titles(words: list[str]) -> list[str]:
    return [word for word in words if word not in _TITLES] or words


def _key(words: list[str]) -> tuple[str, ...]:
    return tuple(sorted(words))


# Ways of comparing names, from the closest to the loosest.
_SIMILAR: list[Callable[[str], tuple[str, ...]]] = [
    lambda name: _key(_words(name)),
    lambda name: _key(_without_titles(_words(name))),
    lambda name: _key([_plain(word) for word in _without_titles(_words(name))]),
    lambda name: _key(
        [_plain(word) for word in _without_titles(_words(name)) if word not in _TYPE_WORDS]
    ),
]


def _match(name: str, register: list[dict]) -> tuple[int | None, str]:
    """The official code for a street's name, and how it matched."""
    same = {row["official_code"] for row in register if _clean(row["name"]) == _clean(name)}
    if len(same) == 1:
        return same.pop(), "same name"
    if same:
        return None, "own"
    for key in _SIMILAR:
        street_key = key(name)
        similar = {row["official_code"] for row in register if key(row["name"]) == street_key}
        if len(similar) == 1:
            return similar.pop(), "similar name"
        if similar:
            return None, "own"
    return None, "own"


def assign_ids(
    streets: Mapping[str, BaseGeometry], register: list[dict], existing: list[dict]
) -> list[dict]:
    """Give each street an ID, keeping the rows already in the ID register.

    `streets` are the street shapes by Hebrew name, and `register` the street register's rows.
    Returns the rows of the ID register, sorted by street: the street, its ID, the official
    name for its code or None, and how it matched: "same name", "similar name" or "own", or
    "checked" if fixed by hand.
    """
    official = {row["code"]: row["name"] for row in register if row["code"] == row["official_code"]}
    rows = {row["street"]: row for row in existing}
    new = {}
    for name in sorted(streets.keys() - rows.keys()):
        code, how = _match(name, register)
        new[name] = {"street": name, "id": code, "register": official.get(code), "match": how}

    _separate_places(streets, rows, new)

    next_id = max([row["id"] + 1 for row in rows.values() if row["id"] >= FIRST_OWN_ID], default=0)
    next_id = max(next_id, FIRST_OWN_ID)
    for row in new.values():
        if row["id"] is None:
            row.update(id=next_id, register=None, match="own")
            next_id += 1
    return [{**rows, **new}[name] for name in sorted(rows.keys() | new.keys())]


def _separate_places(
    streets: Mapping[str, BaseGeometry], existing: dict[str, dict], new: dict[str, dict]
) -> None:
    """Take a code from new streets that don't touch the place that keeps it.

    The place that keeps a code is the one with an existing street that has it, or else the
    one with a street whose name is in the register, or else the longest.
    """
    by_code: dict[int, list[str]] = {}
    for name, row in [*existing.items(), *new.items()]:
        if row["id"] is not None and name in streets:
            by_code.setdefault(row["id"], []).append(name)

    for names in by_code.values():
        if len(names) < 2:
            continue
        places = _places(names, streets)

        def keeps(place: set[str]) -> tuple[bool, bool, float]:
            return (
                any(name in existing for name in place),
                any(new.get(name, {}).get("match") == "same name" for name in place),
                sum(streets[name].length for name in place),
            )

        kept = max(places, key=keeps)
        for place in places:
            for name in place - kept:
                if name in new:
                    new[name]["id"] = None


def _places(names: list[str], streets: Mapping[str, BaseGeometry]) -> list[set[str]]:
    """Group streets into places: streets that touch, directly or through each other."""
    places: list[set[str]] = []
    for name in names:
        touching = [
            place
            for place in places
            if any(streets[name].distance(streets[other]) < _TOUCHING for other in place)
        ]
        merged = {name}.union(*touching)
        places = [place for place in places if place not in touching] + [merged]
    return places


def write_ids(shapes_path: Path, register_path: Path, streets_path: Path) -> list[dict]:
    """Give the streets in a street shapes file IDs, in the streets file.

    Rows already in the file are kept as they are. New rows have no story yet.
    Returns the rows of the ID register, as `assign_ids` does.
    """
    features = json.loads(shapes_path.read_text())["features"]
    streets = {f["properties"]["name"]: shape(f["geometry"]) for f in features}
    register = json.loads(register_path.read_text())["rows"]
    rows = {row["street"]: row for row in read_rows(streets_path)}
    existing = [
        {
            "street": r["street"],
            "id": r["id"],
            "register": r["register_name"],
            "match": r["id_matched_by"],
        }
        for r in rows.values()
    ]
    ids = assign_ids(streets, register, existing)
    no_story = {"guide_entry": None, "guide_entry_matched_by": "none"}
    write_rows(
        streets_path,
        [
            {
                "street": row["street"],
                "id": row["id"],
                "register_name": row["register"],
                "id_matched_by": row["match"],
                "guide_entry": rows.get(row["street"], no_story)["guide_entry"],
                "guide_entry_matched_by": rows.get(row["street"], no_story)[
                    "guide_entry_matched_by"
                ],
            }
            for row in ids
        ],
    )
    return ids
