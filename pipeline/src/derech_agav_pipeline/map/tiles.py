"""Read a PMTiles map file, to check what's in it."""

import gzip
import math
from collections import defaultdict
from functools import cached_property
from pathlib import Path
from typing import Any

import mapbox_vector_tile
from pmtiles.reader import MmapSource, Reader
from shapely.geometry import Point, shape

from .area import Bounds

_EARTH_CIRCUMFERENCE_M = 40_075_016.686


class MapFile:
    """A PMTiles file of vector tiles."""

    def __init__(self, path: Path) -> None:
        self.path = path

    @cached_property
    def _header(self) -> dict[str, Any]:
        with self.path.open("rb") as f:
            return dict(Reader(MmapSource(f)).header())

    @cached_property
    def _metadata(self) -> dict[str, Any]:
        with self.path.open("rb") as f:
            return Reader(MmapSource(f)).metadata()

    @property
    def bounds(self) -> Bounds:
        h = self._header
        return Bounds(
            west=round(h["min_lon_e7"] / 1e7, 6),
            south=round(h["min_lat_e7"] / 1e7, 6),
            east=round(h["max_lon_e7"] / 1e7, 6),
            north=round(h["max_lat_e7"] / 1e7, 6),
        )

    @property
    def min_zoom(self) -> int:
        return self._header["min_zoom"]

    @property
    def max_zoom(self) -> int:
        return self._header["max_zoom"]

    @property
    def layers(self) -> set[str]:
        return {layer["id"] for layer in self._metadata.get("vector_layers", [])}

    def features_at(
        self, lon: float, lat: float, zoom: int, radius_m: float = 30
    ) -> dict[str, list[dict[str, Any]]]:
        """The properties of each feature within `radius_m` of a point, by layer.

        Every layer in the file has an entry, empty if nothing is near the point.
        """
        n = 2**zoom
        x = (lon + 180) / 360 * n
        y = (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * n
        tile_x, tile_y = int(x), int(y)

        found: dict[str, list[dict[str, Any]]] = defaultdict(list)
        for layer in self.layers:
            found[layer] = []

        with self.path.open("rb") as f:
            data = Reader(MmapSource(f)).get(zoom, tile_x, tile_y)
        if not data:
            return found
        if data[:2] == b"\x1f\x8b":
            data = gzip.decompress(data)

        decoded = mapbox_vector_tile.decode(data, default_options={"y_coord_down": True})
        for name, layer in decoded.items():
            extent = layer["extent"]
            point = Point((x - tile_x) * extent, (y - tile_y) * extent)
            metres_per_unit = _EARTH_CIRCUMFERENCE_M * math.cos(math.radians(lat)) / (n * extent)
            radius = radius_m / metres_per_unit
            for feature in layer["features"]:
                if shape(feature["geometry"]).distance(point) <= radius:
                    found[name].append(feature["properties"])
        return found
