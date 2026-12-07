"""Command-line entry point for the street shapes step, which ./go runs."""

import argparse
import json
from pathlib import Path

from .build import build_streets


def street_shapes_main() -> None:
    parser = argparse.ArgumentParser(description="Build Tel Aviv-Yafo's street shapes.")
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("ids", type=Path, help="the streets file, with each street's ID")
    parser.add_argument("out", type=Path, help="GeoJSON file to write")
    args = parser.parse_args()
    rows = json.loads(args.ids.read_text())["streets"]
    streets = build_streets(args.osm, args.out, {row["street"]: row["id"] for row in rows})
    size = args.out.stat().st_size / 1e6
    print(f"Wrote {args.out}: {len(streets)} streets, {size:.1f} MB")
