"""The streets file, processed/streets.json: what we know about each street, by Hebrew name.

Each row is a street in the street shapes, by its Hebrew name in OpenStreetMap, with its
permanent `id`, the official `register_name` for that ID in the street register, and how the
ID was matched (`id_matched_by`), then the `guide_entry` that tells its story, by its Hebrew
<<<<<<< HEAD
heading in the street guide, and how that was matched (`guide_entry_matched_by`): by the
"same name" or a "similar name", "own" for an ID of our own, "none" for no entry, or "by hand".
Last, `checked` says whether a person has checked the row.

Building the street shapes adds a row for each new street. Where both names are the same it's
checked already, and anything else is left for a person to check. Rows already in the file are
kept as they are, so an ID never changes and hand fixes stick.
"""

import json
from collections.abc import Mapping
from pathlib import Path

from shapely.geometry.base import BaseGeometry

from .street_ids.assign import assign_ids
from .street_matches.match import match_streets

=======
heading in the street guide, and how that was matched (`guide_entry_matched_by`). Rows are
fixed by hand, so later runs keep what's there.
"""

import json
from pathlib import Path

>>>>>>> origin/main

def read_rows(path: Path) -> list[dict]:
    """The rows of a streets file, or none if there isn't one yet."""
    return json.loads(path.read_text())["streets"] if path.exists() else []


def write_rows(path: Path, rows: list[dict]) -> None:
    """Write the rows sorted by street, one to a line, so a diff shows each street's change."""
    rows = sorted(rows, key=lambda row: row["street"])
    lines = ",\n".join("    " + json.dumps(row, ensure_ascii=False) for row in rows)
    path.write_text('{\n  "streets": [\n' + lines + "\n  ]\n}\n")
<<<<<<< HEAD


def add_rows(
    streets: Mapping[str, BaseGeometry], register: list[dict], entries: list[dict], rows: list[dict]
) -> list[dict]:
    """Add a row for each street that has none, and return every row, sorted by street.

    `streets` are the street shapes by Hebrew name, `register` the street register's rows and
    `entries` the street guide's. A new row is checked only if both its ID and its entry
    matched by the same name.
    """
    existing = [
        {"street": r["street"], "id": r["id"], "register": r["register_name"], "match": "checked"}
        for r in rows
    ]
    known = {row["street"] for row in rows}
    new_streets = sorted(streets.keys() - known)
    matches = {match["street"]: match for match in match_streets(new_streets, entries)}
    new = [
        {
            "street": row["street"],
            "id": row["id"],
            "register_name": row["register"],
            "id_matched_by": row["match"],
            "guide_entry": matches[row["street"]]["entry"],
            "guide_entry_matched_by": matches[row["street"]]["match"],
            "checked": row["match"] == matches[row["street"]]["match"] == "same name",
        }
        for row in assign_ids(streets, register, existing)
        if row["street"] not in known
    ]
    return sorted([*rows, *new], key=lambda row: row["street"])
=======
>>>>>>> origin/main
