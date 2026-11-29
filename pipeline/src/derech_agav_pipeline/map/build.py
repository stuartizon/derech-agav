"""The pipeline's steps either side of Planetiler: build the sea before, check the map after."""

import math
from pathlib import Path

from shapely.geometry import Polygon, box

from .area import MAP_BOUNDS, MAX_ZOOM, MIN_ZOOM, Bounds
from .sea import read_coastlines, sea_from_coastlines, write_geojson
from .tiles import MapFile

LAYERS = {"sea", "water", "beaches", "parks", "roads", "buildings"}


def build_sea(osm_path: Path, out_path: Path) -> None:
    """Build the sea from the extract's coastline, as GeoJSON for Planetiler."""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    area = _tiles_covering(MAP_BOUNDS, MIN_ZOOM)
    write_geojson(sea_from_coastlines(read_coastlines(osm_path), area), out_path)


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
