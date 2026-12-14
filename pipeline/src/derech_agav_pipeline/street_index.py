"""The street index, processed/street-index.json: what we know about each street, by Hebrew name.

Each row is a street in the street shapes, by its Hebrew name in OpenStreetMap, with its
permanent `id`, the official `register_name` for that ID in the street register, and how the
ID was matched (`id_matched_by`), then the `guide_entry` that tells its story, by its Hebrew
heading in the street guide, and how that was matched (`guide_entry_matched_by`): by the
"same name" or a "similar name", "own" for an ID of our own, "none" for no entry, or "by hand".
Then comes the street's English name, `name_en`, which the app and the map show, and where it
came from (`name_en_from`): "OpenStreetMap", "by hand", or "none" for no name. Last, `checked`
says whether a person has checked the row.

Building the street shapes adds a row for each new street, with OpenStreetMap's English name.
Where both names are the same and it has an English name, it's checked already, and anything
else is left for a person to check. Rows already in the file are
kept as they are, so an ID never changes and hand fixes stick.
"""

import json
from collections.abc import Mapping
from pathlib import Path

from shapely.geometry.base import BaseGeometry

from .street_ids.assign import assign_ids
from .street_matches.match import match_streets

# OpenStreetMap spells some names with the Hebrew geresh and gershayim (׳ ״) on some ways and
# a plain apostrophe and quote mark on others, and they're the same street.
_PLAIN_QUOTE_MARKS = str.maketrans({"׳": "'", "״": '"'})


def street_name(osm_name: str) -> str:
    """The Hebrew name a street is known by here, for a way's name in OpenStreetMap."""
    return osm_name.translate(_PLAIN_QUOTE_MARKS)


def read_rows(path: Path) -> list[dict]:
    """The rows of a street index, or none if there isn't one yet."""
    return json.loads(path.read_text())["streets"] if path.exists() else []


def write_rows(path: Path, rows: list[dict]) -> None:
    """Write the rows sorted by street, one to a line, so a diff shows each street's change."""
    rows = sorted(rows, key=lambda row: row["street"])
    lines = ",\n".join("    " + json.dumps(row, ensure_ascii=False) for row in rows)
    path.write_text('{\n  "streets": [\n' + lines + "\n  ]\n}\n")


def add_rows(
    streets: Mapping[str, BaseGeometry],
    names_en: Mapping[str, str | None],
    register: list[dict],
    entries: list[dict],
    rows: list[dict],
) -> list[dict]:
    """Add a row for each street that has none, and return every row, sorted by street.

    `streets` are the street shapes by Hebrew name, `names_en` their English names in
    OpenStreetMap, `register` the street register's rows and `entries` the street guide's. A new
    row is checked only if both its ID and its entry matched by the same name, and it has an
    English name or is a numbered street, whose number needs none.
    """
    existing = [
        {"street": r["street"], "id": r["id"], "register": r["register_name"], "match": "checked"}
        for r in rows
    ]
    known = {row["street"] for row in rows}
    new_streets = sorted(streets.keys() - known)
    matches = {match["street"]: match for match in match_streets(new_streets, entries)}
    new = [
        _new_row(row, matches[row["street"]], names_en.get(row["street"]))
        for row in assign_ids(streets, register, existing)
        if row["street"] not in known
    ]
    return sorted([*rows, *new], key=lambda row: row["street"])


def _new_row(id_row: dict, match: dict, name_en: str | None) -> dict:
    street = id_row["street"]
    return {
        "street": street,
        "id": id_row["id"],
        "register_name": id_row["register"],
        "id_matched_by": id_row["match"],
        "guide_entry": match["entry"],
        "guide_entry_matched_by": match["match"],
        "name_en": name_en,
        "name_en_from": "OpenStreetMap" if name_en else "none",
        "checked": id_row["match"] == match["match"] == "same name"
        and (name_en is not None or street.isdigit()),
    }
