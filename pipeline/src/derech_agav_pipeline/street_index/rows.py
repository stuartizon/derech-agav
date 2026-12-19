"""The street index, data/lookup/street-index.json: what we know about each street, by Hebrew name.

Each row is a street in the street shapes, in one place: a name on separate streets in different
parts of the city has a row for each, the longest with the lowest ID (see the street shapes).
A row is the street's permanent `id`, its Hebrew name in OpenStreetMap, `name_osm`, its `story`,
by the ID of the street guide entry that tells it, or null, and its English name, `name_en`,
which the app and the map show. A row that still needs a person to check
it has `"draft": true`.

`build-street-index` adds a row for each new street, with OpenStreetMap's English name. Where
both its ID and its story matched by the same name and it has an English name, there's nothing
to check, and anything else is a draft. Rows already in the file are kept as they are, so an ID
never changes and fixes made by hand stick. Most rows have been fixed by hand or with Claude
since they were added.
"""

import json
from collections.abc import Mapping
from pathlib import Path

from shapely.geometry.base import BaseGeometry

from .guide_entries import match_streets
from .ids import FIRST_OWN_ID, assign_ids

# A row's fields, in the order they're written.
_ROW_KEYS = ("id", "name_osm", "story", "name_en", "draft")

# OpenStreetMap spells some names with the Hebrew geresh and gershayim (׳ ״) on some ways and
# a plain apostrophe and quote mark on others, and they're the same street.
_PLAIN_QUOTE_MARKS = str.maketrans({"׳": "'", "״": '"'})


def street_name(osm_name: str) -> str:
    """The Hebrew name a street is known by here, for a way's name in OpenStreetMap."""
    return osm_name.translate(_PLAIN_QUOTE_MARKS)


def place_rows(rows: list[dict]) -> dict[tuple[str, int], dict]:
    """The rows by Hebrew name and place: each name's rows in order of ID, so its longest place
    takes the lowest."""
    by_name: dict[str, list[dict]] = {}
    for row in sorted(rows, key=lambda row: row["id"]):
        by_name.setdefault(row["name_osm"], []).append(row)
    return {
        (name, place): row for name, named in by_name.items() for place, row in enumerate(named)
    }


def add_place_rows(
    places: list[tuple[str, int]], rows: list[dict], headings: Mapping[int, str]
) -> tuple[list[dict], list[dict]]:
    """Add a row for each place with a name that already has a row, but not one for this place.

    The place gets an ID of our own and the name's story and English name, as it's named after
    the same person or thing. Returns every row, sorted by street, and the new rows with how
    they were matched, as `add_rows` does.
    """
    by_place = place_rows(rows)
    next_id = max([FIRST_OWN_ID, *(row["id"] + 1 for row in rows if row["id"] >= FIRST_OWN_ID)])
    new = []
    for name, _ in sorted(set(places) - by_place.keys()):
        first = by_place[name, 0]
        row = {**first, "id": next_id}
        next_id += 1
        new.append(
            {
                **row,
                "register_name": None,
                "story_name": headings.get(row["story"]),
                "id_matched_by": "another place with the same name",
                "story_matched_by": "another place with the same name",
            }
        )
    slim = [{k: v for k, v in row.items() if k in _ROW_KEYS} for row in new]
    return sorted([*rows, *slim], key=lambda row: row["name_osm"]), new


def read_rows(path: Path) -> list[dict]:
    """The rows of a street index, or none if there isn't one yet."""
    return json.loads(path.read_text())["streets"] if path.exists() else []


def write_rows(path: Path, rows: list[dict]) -> None:
    """Write the rows sorted by street, one to a line, so a diff shows each street's change.

    Each row's fields are written in one order, its ID first.
    """
    rows = sorted(rows, key=lambda row: row["name_osm"])
    ordered = [{key: row[key] for key in _ROW_KEYS if key in row} for row in rows]
    lines = ",\n".join("    " + json.dumps(row, ensure_ascii=False) for row in ordered)
    path.write_text('{\n  "streets": [\n' + lines + "\n  ]\n}\n")


def add_rows(
    streets: Mapping[str, BaseGeometry],
    names_en: Mapping[str, str | None],
    register: list[dict],
    entries: list[dict],
    rows: list[dict],
) -> tuple[list[dict], list[dict]]:
    """Add a row for each street that has none, and return every row, sorted by street.

    `streets` are the street shapes by Hebrew name, `names_en` their English names in
    OpenStreetMap, `register` the street register's rows and `entries` the street guide's. A new
    row is a draft unless both its ID and its story matched by the same name, and it has an
    English name or is a numbered street, whose number needs none.

    Also returns the new rows, each with how its ID and story were matched, its name in the
    register and its story's heading, for a person checking them. Those aren't kept in the
    street index.
    """
    known = {row["name_osm"] for row in rows}
    new_streets = sorted(streets.keys() - known)
    matches = {match["street"]: match for match in match_streets(new_streets, entries)}
    headings = {entry["id"]: entry["name"] for entry in entries}
    new = [
        _new_row(row, matches[row["street"]], names_en.get(row["street"]), headings)
        for row in assign_ids(
            streets, register, [{"street": r["name_osm"], "id": r["id"]} for r in rows]
        )
        if row["street"] not in known
    ]
    slim = [{k: v for k, v in row.items() if k in _ROW_KEYS} for row in new]
    return sorted([*rows, *slim], key=lambda row: row["name_osm"]), new


def _new_row(id_row: dict, match: dict, name_en: str | None, headings: dict[int, str]) -> dict:
    street = id_row["street"]
    sure = id_row["match"] == match["match"] == "same name"
    row = {
        "id": id_row["id"],
        "name_osm": street,
        "story": match["story"],
        "name_en": name_en,
    }
    if not (sure and (name_en is not None or street.isdigit())):
        row["draft"] = True
    return {
        **row,
        "register_name": id_row["register"],
        "story_name": headings.get(match["story"]),
        "id_matched_by": id_row["match"],
        "story_matched_by": match["match"],
    }
