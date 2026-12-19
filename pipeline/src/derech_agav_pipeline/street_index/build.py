"""Add rows for new streets to the street index, from an OpenStreetMap extract."""

import json
from pathlib import Path

from shapely.ops import unary_union

from ..street_shapes.build import Street, read_city, read_streets
from .rows import add_place_rows, add_rows, place_rows, read_rows, write_rows


def build_street_index(
    osm_path: Path, register_path: Path, guide_path: Path, streets_path: Path
) -> list[dict]:
    """Add a row to the street index for each street in the extract that has none.

    A new row gets its ID from the street register and its story from the street guide, to
    check by hand. The rows already there are kept as they are. Returns the new rows, each with
    how it was matched and its name in the register, for the report.
    """
    streets = read_streets(osm_path, read_city(osm_path))
    old = read_rows(streets_path)
    known = place_rows(old)
    if all((street.name, street.place) in known for street in streets):
        return []
    register = json.loads(register_path.read_text())["rows"]
    entries = json.loads(guide_path.read_text())["entries"]
    # A new name gets its row, and its longest place its ID, as one street, from all its places.
    places_by_name: dict[str, list[Street]] = {}
    for street in streets:
        places_by_name.setdefault(street.name, []).append(street)
    rows, new = add_rows(
        {
            name: unary_union([p.geometry for p in places])
            for name, places in places_by_name.items()
        },
        {name: places[0].name_en for name, places in places_by_name.items()},
        register,
        entries,
        old,
    )
    headings = {entry["id"]: entry["name"] for entry in entries}
    rows, new_places = add_place_rows([(s.name, s.place) for s in streets], rows, headings)
    write_rows(streets_path, rows)
    return new + new_places


def gone_streets(osm_path: Path, previous_path: Path, streets_path: Path) -> list[dict]:
    """The rows of streets in the previous street shapes that are no longer in the extract.

    These are usually streets renamed in OpenStreetMap: the new name gets a new row, and a
    person decides whether it should keep the old row's ID, so people's walked streets stay
    walked. Streets already gone before the previous shapes aren't listed again, and nor are
    streets whose ID a street in the extract has, such as a respelling that matched the same ID.
    """
    now = {street.name for street in read_streets(osm_path, read_city(osm_path))}
    features = json.loads(previous_path.read_text())["features"]
    before = {feature["properties"]["name"] for feature in features}
    gone = before - now
    rows = read_rows(streets_path)
    ids_now = {row["id"] for row in rows if row["name_osm"] in now}
    return [row for row in rows if row["name_osm"] in gone and row["id"] not in ids_now]


def report(new: list[dict], gone: list[dict]) -> str:
    """What a person needs to do about new and gone streets, as Markdown for a pull request."""
    parts = []
    if new:
        parts.append(
            f"**{_streets(len(new))} new**, with rows in `pipeline/data/lookup/street-index.json`. "
            "Check each row with `draft`, by hand or by asking Claude: the ID and the story, which "
            "matched as the table says, and the English name, which comes from OpenStreetMap and "
            "may not follow our rules (see English names in pipeline/README.md). Fix what's "
            "wrong, then remove `draft`. CI fails while any row is a draft.\n\n"
            + _table(
                [
                    "Street",
                    "ID",
                    "ID matched by",
                    "Story",
                    "Story matched by",
                    "English name",
                    "Draft",
                ],
                [
                    [
                        row["name_osm"],
                        f"{row['id']} ({row['register_name'] or 'our own'})",
                        row["id_matched_by"],
                        _story(row),
                        row["story_matched_by"],
                        row["name_en"] or "none",
                        "yes" if row.get("draft") else "no",
                    ]
                    for row in new
                ],
            )
        )
    if gone:
        parts.append(
            f"**{_streets(len(gone))} no longer in OpenStreetMap.** If one was renamed, give its "
            "new row this row's ID, so people who walked it keep it walked. Rows are never "
            "removed, so an ID is never reused.\n\n"
            + _table(
                ["Street", "ID", "Story", "English name"],
                [[row["name_osm"], str(row["id"]), _story(row), row["name_en"]] for row in gone],
            )
        )
    return "\n\n".join(parts)


def _story(row: dict) -> str:
    """A row's story, by its ID and, for a new row, its heading."""
    if row["story"] is None:
        return "none"
    return f"{row['story']} ({row['story_name']})" if row.get("story_name") else str(row["story"])


def _table(header: list[str], rows: list[list[str | None]]) -> str:
    lines = [header, ["---"] * len(header), *rows]
    return "\n".join("| " + " | ".join(cell or "none" for cell in line) + " |" for line in lines)


def _streets(count: int) -> str:
    return f"{count} street is" if count == 1 else f"{count} streets are"
