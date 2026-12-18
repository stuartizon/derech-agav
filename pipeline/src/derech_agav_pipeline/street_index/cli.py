"""Command-line entry point for the street index step, which ./go runs."""

import argparse
from pathlib import Path

from .build import build_street_index, gone_streets, report


def street_index_main() -> None:
    parser = argparse.ArgumentParser(
        description="Add rows for new streets to the street index, to check by hand."
    )
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("register", type=Path, help="the street register, from data.gov.il")
    parser.add_argument("guide", type=Path, help="the parsed Hebrew street guide")
    parser.add_argument("streets", type=Path, help="the street index, street-index.json")
    parser.add_argument(
        "--previous",
        type=Path,
        help="the last published street shapes, to list the streets no longer in the extract",
    )
    parser.add_argument(
        "--report", type=Path, help="Markdown file to write what a person needs to check to"
    )
    args = parser.parse_args()
    new = build_street_index(args.osm, args.register, args.guide, args.streets)
    gone = gone_streets(args.osm, args.previous, args.streets) if args.previous else []

    for row in new:
        id_note = row["register_name"] or "an ID of our own"
        story_note = f"story {row['story']}, {row['story_name']}" if row["story"] else "no story"
        print(
            f"New: {row['name_osm']}: {row['id']}, {id_note} ({row['id_matched_by']}); "
            f"{story_note} ({row['story_matched_by']})"
            + (", to check" if row.get("draft") else "")
        )
    for row in gone:
        print(f"Gone: {row['name_osm']}: {row['id']}")
    print(f"Added {len(new)} new streets to {args.streets}; {len(gone)} streets gone")
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(report(new, gone))
