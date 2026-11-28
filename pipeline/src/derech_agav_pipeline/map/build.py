"""Build the offline Tel Aviv map."""

import math
import subprocess
import tempfile
from pathlib import Path

from shapely.geometry import Polygon, box

from .area import MAP_BOUNDS, MAX_ZOOM, MIN_ZOOM, Bounds
from .planetiler import planetiler_jar
from .sea import read_coastlines, sea_from_coastlines, write_geojson
from .tiles import MapFile

SCHEMA = Path(__file__).with_name("planetiler.yml")
LAYERS = {"sea", "water", "green", "roads", "buildings"}


def build_map(osm_path: Path, out_path: Path) -> None:
    """Build the map from an OpenStreetMap extract, and check it."""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        workdir = Path(tmp)
        sea_path = workdir / "sea.geojson"
        sea = sea_from_coastlines(read_coastlines(osm_path), _tiles_covering(MAP_BOUNDS, MIN_ZOOM))
        write_geojson(sea, sea_path)
        subprocess.run(
            [
                "java",
                "-jar",
                str(planetiler_jar()),
                "generate-custom",
                f"--schema={SCHEMA}",
                f"--osm_path={osm_path.resolve()}",
                f"--sea_path={sea_path}",
                f"--output={out_path.resolve()}",
                f"--bounds={MAP_BOUNDS.as_arg()}",
                f"--minzoom={MIN_ZOOM}",
                f"--maxzoom={MAX_ZOOM}",
                f"--tmpdir={workdir / 'planetiler'}",
                "--force",
            ],
            cwd=workdir,
            check=True,
        )
    problems = check_map(out_path)
    if problems:
        raise ValueError("The map failed its checks:\n" + "\n".join(problems))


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
