"""The pipeline's steps either side of Planetiler.

Before it, build the sea and the city's edge; after it, check the map.
"""

import json
import math
from pathlib import Path

from shapely.geometry import Polygon, box, shape
from shapely.geometry.base import BaseGeometry
from shapely.ops import unary_union

from ..street_shapes.build import read_city
from .area import MAP_BOUNDS, MAX_ZOOM, MIN_ZOOM, Bounds
from .city_edge import city_limit, outside_city
from .sea import read_coastlines, sea_from_coastlines, write_geojson
from .tiles import MapFile

LAYERS = {"sea", "water", "beaches", "parks", "roads", "buildings", "outside_city", "city_limit"}


def build_sea(osm_path: Path, out_path: Path) -> None:
    """Build the sea from the extract's coastline, as GeoJSON for Planetiler."""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    area = _tiles_covering(MAP_BOUNDS, MIN_ZOOM)
    write_geojson(sea_from_coastlines(read_coastlines(osm_path), area), out_path)


def build_city_edge(osm_path: Path, sea_path: Path, out_dir: Path) -> None:
    """Build the land outside the city and the city limit, as GeoJSON for Planetiler.

    Writes outside-city.geojson and city-limit.geojson to `out_dir`.
    """
    out_dir.mkdir(parents=True, exist_ok=True)
    city = read_city(osm_path)
    sea = _read_geojson(sea_path)
    area = _tiles_covering(MAP_BOUNDS, MIN_ZOOM)
    write_geojson(outside_city(area, city, sea), out_dir / "outside-city.geojson")
    write_geojson(city_limit(city, sea), out_dir / "city-limit.geojson")


def check_map(path: Path) -> list[str]:
    """Check a map file covers the right area, zooms and layers. Returns any problems."""
    tiles = MapFile(path)
    problems = []
    if tiles.bounds != MAP_BOUNDS:
        problems.append(f"bounds are {tiles.bounds}, expected {MAP_BOUNDS}")
    if (tiles.min_zoom, tiles.max_zoom) != (MIN_ZOOM, MAX_ZOOM):
        problems.append(
            f"zooms are {tiles.min_zoom} to {tiles.max_zoom}, expected {MIN_ZOOM} to {MAX_ZOOM}"
        )
    if tiles.layers != LAYERS:
        problems.append(f"layers are {sorted(tiles.layers)}, expected {sorted(LAYERS)}")
    return problems


def _read_geojson(path: Path) -> BaseGeometry:
    features = json.loads(path.read_text())["features"]
    return unary_union([shape(feature["geometry"]) for feature in features])


def _tiles_covering(bounds: Bounds, zoom: int) -> Polygon:
    """The area of the tiles at `zoom` that cover `bounds`.

    Low-zoom tiles reach well beyond the map's bounds, so the sea has to as well.
    """
    n = 2**zoom

    def tile_x(lon: float) -> float:
        return (lon + 180) / 360 * n

    def tile_y(lat: float) -> float:
        return (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * n

    def lon(x: float) -> float:
        return x / n * 360 - 180

    def lat(y: float) -> float:
        return math.degrees(math.atan(math.sinh(math.pi * (1 - 2 * y / n))))

    west, east = math.floor(tile_x(bounds.west)), math.floor(tile_x(bounds.east)) + 1
    north, south = math.floor(tile_y(bounds.north)), math.floor(tile_y(bounds.south)) + 1
    return box(lon(west), lat(south), lon(east), lat(north))
