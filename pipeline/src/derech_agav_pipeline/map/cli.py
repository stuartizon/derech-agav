"""The build-map command."""

import argparse
from pathlib import Path

from .build import build_map


def main() -> None:
    parser = argparse.ArgumentParser(description="Build the offline Tel Aviv map.")
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("out", type=Path, help="map file to write (.pmtiles)")
    args = parser.parse_args()
    build_map(args.osm, args.out)
    print(f"Wrote {args.out} ({args.out.stat().st_size / 1e6:.1f} MB)")
