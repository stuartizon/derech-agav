"""Build the sea from OpenStreetMap coastline ways.

OpenStreetMap has no sea polygons, only coastline ways, drawn with the land on
their left. Planetiler's usual answer is a worldwide water-polygons download of
nearly 1 GB, which is a lot for one city's stretch of beach, so the sea is built
here instead: the coastline cuts the area into pieces, and each piece is sea or
land depending on which side of the coastline it's on.
"""

import json
from collections import Counter
from collections.abc import Iterable
from pathlib import Path

import osmium
from osmium.osm import NODE, WAY, Way
from shapely import STRtree
from shapely.geometry import LineString, Point, Polygon, mapping
from shapely.geometry.base import BaseGeometry
from shapely.ops import polygonize, unary_union

# How far either side of a coastline segment to look, as a fraction of its length.
_SIDE_OFFSET = 1e-3


def read_coastlines(osm_path: Path) -> list[LineString]:
    """Read every natural=coastline way in an OpenStreetMap extract."""
    coastlines = []
    for obj in osmium.FileProcessor(str(osm_path), NODE | WAY).with_locations():
        if isinstance(obj, Way) and obj.tags.get("natural") == "coastline":
            points = [(node.lon, node.lat) for node in obj.nodes]
            if len(points) >= 2:
                coastlines.append(LineString(points))
    return coastlines


def sea_from_coastlines(coastlines: Iterable[LineString], area: Polygon) -> BaseGeometry:
    """The part of `area` that's sea, given coastlines with the land on their left."""
    lines = [line for line in coastlines if line.intersects(area)]
    if not lines:
        return Polygon()
    coast = unary_union(lines).intersection(area)
    pieces = list(polygonize(unary_union([area.exterior, coast])))
    tree = STRtree(pieces)

    votes: Counter[int] = Counter()
    for line in _lines(coast):
        coords = list(line.coords)
        for (x1, y1), (x2, y2) in zip(coords, coords[1:], strict=False):
            dx, dy = (x2 - x1) * _SIDE_OFFSET, (y2 - y1) * _SIDE_OFFSET
            mid_x, mid_y = (x1 + x2) / 2, (y1 + y2) / 2
            # Rotating the direction clockwise points right, to the sea.
            for side, vote in (((dy, -dx), 1), ((-dy, dx), -1)):
                point = Point(mid_x + side[0], mid_y + side[1])
                for index in tree.query(point, predicate="within"):
                    votes[int(index)] += vote

    return unary_union([piece for index, piece in enumerate(pieces) if votes[index] > 0])


def write_geojson(geometry: BaseGeometry, path: Path) -> None:
    """Write a geometry as a GeoJSON feature collection with one feature."""
    features = [] if geometry.is_empty else [_feature(geometry)]
    path.write_text(json.dumps({"type": "FeatureCollection", "features": features}))


def _feature(geometry: BaseGeometry) -> dict[str, object]:
    return {"type": "Feature", "properties": {}, "geometry": mapping(geometry)}


def _lines(geometry: BaseGeometry) -> list[LineString]:
    if isinstance(geometry, LineString):
        return [geometry]
    return [g for g in getattr(geometry, "geoms", []) if isinstance(g, LineString)]
