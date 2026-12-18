"""Command-line entry point for the street index step, which ./go runs."""

import argparse
from pathlib import Path

from .build import build_street_index


def street_index_main() -> None:
    parser = argparse.ArgumentParser(
        description="Add rows for new streets to the street index, to check by hand."
    )
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("register", type=Path, help="the street register, from data.gov.il")
    parser.add_argument("guide", type=Path, help="the parsed Hebrew street guide")
    parser.add_argument("streets", type=Path, help="the street index, street-index.json")
    args = parser.parse_args()
    new = build_street_index(args.osm, args.register, args.guide, args.streets)

    for row in new:
        id_note = row["register_name"] or "an ID of our own"
        entry_note = row["guide_entry"] or "no story"
        print(
            f"New: {row['street']}: {row['id']}, {id_note} ({row['id_matched_by']}); "
            f"{entry_note} ({row['guide_entry_matched_by']})"
            + ("" if row["checked"] else ", to check")
        )
    print(f"Added {len(new)} new streets to {args.streets}")
