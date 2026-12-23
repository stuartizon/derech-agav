"""Work out which neighborhoods each street is in.

The neighborhoods are OpenStreetMap areas, chosen by hand in data/lookup/neighborhoods.json. Each
has our English name for it and the areas that make it up, usually one. OpenStreetMap has more
areas than these: some lie on top of others, and some are parks.
"""

import json
from collections.abc import Collection, Iterable, Mapping
from pathlib import Path

import osmium
import osmium.filter
import osmium.geom
import shapely
from osmium.osm import Area
from shapely.geometry.base import BaseGeometry
from shapely.ops import unary_union

# A street is in every neighborhood with at least this much of it, in metres, or this share of it,
# so a long street is in each one it properly runs through, and a short one always counts.
_ENOUGH_METRES = 150
_ENOUGH_SHARE = 0.25

# Streets often make the line between two neighborhoods, so one this close, in metres, to a
# neighborhood is in it. Otherwise it would be in whichever side the line happens to fall.
_ON_THE_LINE = 5

# The size of a degree of longitude and of latitude in Tel Aviv, in metres.
_METRES_PER_DEGREE = (94_400, 110_900)


def read_neighborhoods(osm_path: Path, neighborhoods_path: Path) -> dict[str, BaseGeometry]:
    """Read each neighborhood's area from an OpenStreetMap extract, by our name for it."""
    neighborhoods = json.loads(neighborhoods_path.read_text())
    if not neighborhoods:
        return {}
    wanted = {osm_id for neighborhood in neighborhoods for osm_id in neighborhood["osm"]}
    areas = {}
    # Only look at the ways and relations with one of these tags, since there are millions.
    keys = osmium.filter.KeyFilter("place", "boundary", "landuse")
    for obj in osmium.FileProcessor(str(osm_path)).with_areas(keys).with_filter(keys):
        if isinstance(obj, Area):
            osm_id = f"{'way' if obj.from_way() else 'relation'}/{obj.orig_id()}"
            if osm_id in wanted:
                wkb = osmium.geom.WKBFactory().create_multipolygon(obj)
                areas[osm_id] = shapely.from_wkb(wkb)
    missing = [
        f"{neighborhood['name']} ({osm_id})"
        for neighborhood in neighborhoods
        for osm_id in neighborhood["osm"]
        if osm_id not in areas
    ]
    if missing:
        raise ValueError(
            f"These neighborhoods in {neighborhoods_path} aren't areas in {osm_path}: "
            f"{', '.join(missing)}. Find what replaced them on openstreetmap.org."
        )
    return {
        neighborhood["name"]: unary_union([areas[osm_id] for osm_id in neighborhood["osm"]])
        for neighborhood in neighborhoods
    }


def in_metres(shape: BaseGeometry) -> BaseGeometry:
    """A shape in longitude and latitude, in metres instead."""
    return shapely.transform(shape, lambda xy: xy * _METRES_PER_DEGREE)


def neighborhoods_of(street: BaseGeometry, areas: Mapping[str, BaseGeometry]) -> list[str]:
    """The names of the neighborhoods a street is in, sorted."""
    line = in_metres(street)
    enough = min(_ENOUGH_METRES, _ENOUGH_SHARE * line.length)
    return sorted(
        name
        for name, area in areas.items()
        # Far quicker than measuring, and true of nearly every pair.
        if not area.disjoint(street.envelope.buffer(0.001))
        and line.intersection(in_metres(area).buffer(_ON_THE_LINE)).length >= enough
    )


def streets_in_each(
    features: Iterable[dict], with_story: Collection[int], names: Iterable[str]
) -> dict[str | None, list[str]]:
    """The streets with a story in each neighborhood, to check, and under None, those in none."""
    streets: dict[str | None, list[str]] = {name: [] for name in names}
    for feature in features:
        properties = feature["properties"]
        if properties["id"] in with_story:
            for name in properties["neighborhoods"] or [None]:
                streets.setdefault(name, []).append(properties["name_en"])
    return {name: sorted(in_it) for name, in_it in streets.items()}
