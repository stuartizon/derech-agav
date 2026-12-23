"""Command-line entry point for the street shapes step, which ./go runs."""

import argparse
import json
from pathlib import Path

from ..street_index.rows import read_rows
from .build import build_streets
from .neighborhoods import streets_in_each


def street_shapes_main() -> None:
    parser = argparse.ArgumentParser(description="Build Tel Aviv-Yafo's street shapes.")
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("streets", type=Path, help="the street index, street-index.json")
    parser.add_argument("neighborhoods", type=Path, help="the neighborhoods, neighborhoods.json")
    parser.add_argument("out", type=Path, help="GeoJSON file to write")
    args = parser.parse_args()
    streets = build_streets(args.osm, args.streets, args.neighborhoods, args.out)

    size = args.out.stat().st_size / 1e6
    print(f"Wrote {args.out}: {len(streets)} streets, {size:.1f} MB")

    with_story = {row["id"] for row in read_rows(args.streets) if row["story"] is not None}
    names = [neighborhood["name"] for neighborhood in json.loads(args.neighborhoods.read_text())]
    print("\nStreets with a story in each neighborhood:")
    for name, in_it in streets_in_each(streets, with_story, names).items():
        if name is not None:
            print(f"{len(in_it):5} {name}")
        else:
            print(f"{len(in_it):5} in none: {', '.join(in_it)}")
