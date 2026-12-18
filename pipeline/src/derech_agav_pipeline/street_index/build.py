"""Add rows for new streets to the street index, from an OpenStreetMap extract."""

import json
from pathlib import Path

from ..street_shapes.build import read_city, read_streets
from .rows import add_rows, read_rows, write_rows


def build_street_index(
    osm_path: Path, register_path: Path, guide_path: Path, streets_path: Path
) -> list[dict]:
    """Add a row to the street index for each street in the extract that has none.

    A new row gets its ID from the street register and its story from the street guide, to
    check by hand. The rows already there are kept as they are. Returns the new rows.
    """
    streets = read_streets(osm_path, read_city(osm_path))
    old = read_rows(streets_path)
    known = {row["street"] for row in old}
    if all(street.name in known for street in streets):
        return []
    register = json.loads(register_path.read_text())["rows"]
    entries = json.loads(guide_path.read_text())["entries"]
    rows = add_rows(
        {s.name: s.geometry for s in streets},
        {s.name: s.name_en for s in streets},
        register,
        entries,
        old,
    )
    write_rows(streets_path, rows)
    return [row for row in rows if row["street"] not in known]
