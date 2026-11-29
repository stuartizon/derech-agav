"""Command-line entry points for the map steps, which ./go runs."""

import argparse
import sys
from pathlib import Path

from .build import build_city_edge, build_sea, check_map


def sea_main() -> None:
    parser = argparse.ArgumentParser(description="Build the sea from an extract's coastline.")
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("out", type=Path, help="GeoJSON file to write")
    args = parser.parse_args()
    build_sea(args.osm, args.out)
    print(f"Wrote {args.out}")


def city_edge_main() -> None:
    parser = argparse.ArgumentParser(
        description="Build the land outside Tel Aviv-Yafo and the city limit."
    )
    parser.add_argument("osm", type=Path, help="OpenStreetMap extract (.osm.pbf)")
    parser.add_argument("sea", type=Path, help="the sea, as built by build-sea")
    parser.add_argument("out", type=Path, help="folder to write the GeoJSON files to")
    args = parser.parse_args()
    build_city_edge(args.osm, args.sea, args.out)
    print(f"Wrote {args.out / 'outside-city.geojson'} and {args.out / 'city-limit.geojson'}")


def check_main() -> None:
    parser = argparse.ArgumentParser(description="Check a built map's area, zooms and layers.")
    parser.add_argument("map", type=Path, help="map file (.pmtiles)")
    args = parser.parse_args()
    problems = check_map(args.map)
    if problems:
        sys.exit("The map failed its checks:\n" + "\n".join(problems))
    print(f"{args.map} passed its checks ({args.map.stat().st_size / 1e6:.1f} MB)")
