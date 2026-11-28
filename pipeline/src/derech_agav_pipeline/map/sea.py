"""Build the sea from OpenStreetMap coastline ways."""

from collections.abc import Iterable
from pathlib import Path

from shapely.geometry import LineString, MultiPolygon, Polygon


def read_coastlines(osm_path: Path) -> list[LineString]:
    raise NotImplementedError


def sea_from_coastlines(coastlines: Iterable[LineString], area: Polygon) -> MultiPolygon:
    raise NotImplementedError
