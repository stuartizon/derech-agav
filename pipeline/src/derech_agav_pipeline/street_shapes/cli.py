"""Command-line entry point for the street shapes step, which ./go runs."""

import argparse
from pathlib import Path

from .build import build_streets


def street_shapes_main() -> None:
    parser = argparse.ArgumentParser(description="Build Tel Aviv-Yafo's street shapes.")
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("streets", type=Path, help="the street index, street-index.json")
    parser.add_argument("out", type=Path, help="GeoJSON file to write")
    args = parser.parse_args()
    streets = build_streets(args.osm, args.streets, args.out)

    size = args.out.stat().st_size / 1e6
    print(f"Wrote {args.out}: {len(streets)} streets, {size:.1f} MB")
