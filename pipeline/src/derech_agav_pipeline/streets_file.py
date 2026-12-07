"""The streets file, processed/streets.json: what we know about each street, by Hebrew name.

Each row is a street in the street shapes, by its Hebrew name in OpenStreetMap, with its
permanent `id`, the official `register_name` for that ID in the street register, and how the
ID was matched (`id_matched_by`), then the `guide_entry` that tells its story, by its Hebrew
heading in the street guide, and how that was matched (`guide_entry_matched_by`). Rows are
fixed by hand, so later runs keep what's there.
"""

import json
from pathlib import Path


def read_rows(path: Path) -> list[dict]:
    """The rows of a streets file, or none if there isn't one yet."""
    return json.loads(path.read_text())["streets"] if path.exists() else []


def write_rows(path: Path, rows: list[dict]) -> None:
    """Write the rows sorted by street, one to a line, so a diff shows each street's change."""
    rows = sorted(rows, key=lambda row: row["street"])
    lines = ",\n".join("    " + json.dumps(row, ensure_ascii=False) for row in rows)
    path.write_text('{\n  "streets": [\n' + lines + "\n  ]\n}\n")
