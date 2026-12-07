"""The streets file, processed/streets.json: what we know about each street, by Hebrew name.

Each row is a street in the street shapes, by its Hebrew name in OpenStreetMap, with its
permanent `id`, the official `register` name for it and how it matched the street register
(`register_match`), and the street guide `entry` that tells its story and how it matched the
guide (`entry_match`).

Building the street shapes adds a row for each new street. It fills in what it's sure of,
where the names are the same, and marks anything else "to check" for a person. Rows already
in the file are kept as they are, so an ID never changes and hand fixes stick.
"""

import json
from collections.abc import Mapping
from pathlib import Path

from shapely.geometry.base import BaseGeometry

from .street_ids.assign import assign_ids
from .street_matches.match import match_streets


def read_rows(path: Path) -> list[dict]:
    """The rows of a streets file, or none if there isn't one yet."""
    return json.loads(path.read_text())["streets"] if path.exists() else []


def write_rows(path: Path, rows: list[dict]) -> None:
    """Write the rows sorted by street, one to a line, so a diff shows each street's change."""
    rows = sorted(rows, key=lambda row: row["street"])
    lines = ",\n".join("    " + json.dumps(row, ensure_ascii=False) for row in rows)
    path.write_text('{\n  "streets": [\n' + lines + "\n  ]\n}\n")


def add_rows(
    streets: Mapping[str, BaseGeometry], register: list[dict], entries: list[dict], rows: list[dict]
) -> list[dict]:
    """Add a row for each street that has none, and return every row, sorted by street.

    `streets` are the street shapes by Hebrew name, `register` the street register's rows and
    `entries` the street guide's. A new row's ID and entry are "same name" where the names
    are the same, and "to check" otherwise.
    """
    existing = [
        {"street": r["street"], "id": r["id"], "register": r["register"], "match": "checked"}
        for r in rows
    ]
    known = {row["street"] for row in rows}
    new_streets = sorted(streets.keys() - known)
    matches = {match["street"]: match for match in match_streets(new_streets, entries)}
    new = [
        {
            "street": row["street"],
            "id": row["id"],
            "register": row["register"],
            "register_match": _sure(row["match"]),
            "entry": matches[row["street"]]["entry"],
            "entry_match": _sure(matches[row["street"]]["match"]),
        }
        for row in assign_ids(streets, register, existing)
        if row["street"] not in known
    ]
    return sorted([*rows, *new], key=lambda row: row["street"])


def _sure(how: str) -> str:
    return how if how == "same name" else "to check"
