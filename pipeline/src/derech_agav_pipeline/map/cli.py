"""Command-line entry points for the map steps, which the justfile runs."""

import argparse
import sys
from pathlib import Path

from .build import build_sea, check_map
from .glyphs import build_glyphs


def sea_main() -> None:
    parser = argparse.ArgumentParser(description="Build the sea from an extract's coastline.")
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("out", type=Path, help="GeoJSON file to write")
    args = parser.parse_args()
    build_sea(args.osm, args.out)
    print(f"Wrote {args.out}")


def check_main() -> None:
    parser = argparse.ArgumentParser(description="Check a built map's area, zooms and layers.")
    parser.add_argument("map", type=Path, help="map file (.pmtiles)")
    args = parser.parse_args()
    problems = check_map(args.map)
    if problems:
        sys.exit("The map failed its checks:\n" + "\n".join(problems))
    print(f"{args.map} passed its checks ({args.map.stat().st_size / 1e6:.1f} MB)")


def glyphs_main() -> None:
    parser = argparse.ArgumentParser(description="Build the map's label glyphs from a font.")
    parser.add_argument("font", type=Path, help="font file (.ttf)")
    parser.add_argument("fontstack", help="fontstack name used in the map style")
    parser.add_argument("out", type=Path, help="glyphs directory to write into")
    args = parser.parse_args()
    build_glyphs(args.font, args.fontstack, args.out)
    print(f"Wrote {args.out / args.fontstack}")
