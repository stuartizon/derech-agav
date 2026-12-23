"""Build the street shapes the app matches your location against.

A street, here, is the OpenStreetMap ways in Tel Aviv-Yafo with the same Hebrew name, in one
place. Long streets are split into many ways in OpenStreetMap, at junctions and wherever their
tags change, so the ways are grouped back together by name. Names that differ only in Hebrew or
plain quote marks (ע״ש or ע"ש) are the same name.

Some names are on separate streets in different parts of the city, such as Bilu Street in Jaffa
and in the centre. Walking one shouldn't color in the other, so ways more than about 800 m from
any other way with their name make a place of their own, a street with its own row in the street
index and its own ID. The gaps in one road are shorter: OpenStreetMap's pieces of a street can
stop a few hundred metres apart, at a junction or a park. The places with one name are numbered
from the longest, and take that name's rows in order of ID, so the longest keeps the ID it
always had, from the register.
"""

import json
from collections import Counter, defaultdict
from dataclasses import dataclass
from pathlib import Path

import osmium
import osmium.filter
import osmium.geom
import shapely
from osmium.osm import NODE, WAY, Area, Way
from shapely.geometry import LineString, MultiLineString, mapping
from shapely.geometry.base import BaseGeometry
from shapely.ops import linemerge, unary_union

from ..street_index.rows import place_rows, read_rows, street_name
from .neighborhoods import neighborhoods_of, read_neighborhoods

# Tel Aviv-Yafo's Wikidata ID, which picks out its municipal boundary in OpenStreetMap.
TEL_AVIV_YAFO_WIKIDATA = "Q33935"

# The kinds of OpenStreetMap highway you can walk along. Motorways and trunk roads,
# their slip roads, and roads being built or only planned are left out.
WALKABLE = frozenset(
    {
        "primary",
        "secondary",
        "tertiary",
        "unclassified",
        "residential",
        "living_street",
        "pedestrian",
        "service",
        "footway",
        "path",
        "steps",
        "cycleway",
        "track",
    }
)

# Service roads are mostly driveways, car park aisles and ramps, but some of the city's
# real streets are mapped as service roads too. The ones that aren't streets have names
# that describe them, starting with these words: "floor" (the Central Bus Station's
# ramps), "entrance", "exit" and "service road".
_NOT_STREET_NAMES = ("קומה ", "כניסה ", "יציאה ", "דרך שירות")

# Ways with one name this far apart, in degrees (about 800 m), are separate places.
_SAME_PLACE = 0.008

# How far, in degrees (about 10 m), the city limit may stray when simplified.
_CITY_TOLERANCE = 0.0001

# Coordinates are written to 6 decimal places, about 10 cm, which is plenty for GPS.
_PRECISION = 6


@dataclass(frozen=True)
class Street:
    """A named street: the OpenStreetMap ways in the city with that Hebrew name, in one place.

    `place` numbers the places with that name, the longest 0.
    """

    name: str
    name_en: str | None
    osm_way_ids: list[int]
    geometry: MultiLineString
    place: int = 0


def read_city(osm_path: Path) -> BaseGeometry:
    """Read Tel Aviv-Yafo's municipal boundary from an OpenStreetMap extract."""
    areas = []
    processor = osmium.FileProcessor(str(osm_path)).with_areas(osmium.filter.KeyFilter("boundary"))
    for obj in processor:
        if (
            isinstance(obj, Area)
            and not obj.from_way()
            and obj.tags.get("boundary") == "administrative"
            and obj.tags.get("wikidata") == TEL_AVIV_YAFO_WIKIDATA
        ):
            wkb = osmium.geom.WKBFactory().create_multipolygon(obj)
            areas.append(shapely.from_wkb(wkb))
    if not areas:
        raise ValueError(
            f"Tel Aviv-Yafo's boundary (wikidata={TEL_AVIV_YAFO_WIKIDATA}) isn't in {osm_path}"
        )
    return unary_union(areas)


def read_streets(osm_path: Path, city: BaseGeometry) -> list[Street]:
    """Read the named, walkable streets in `city`, sorted by Hebrew name and place.

    A way that crosses the city line is kept whole, so a street on the edge of the
    city is still recognised from the far side of the road.
    """
    shapely.prepare(city)
    ways: defaultdict[str, list[tuple[int, str | None, LineString]]] = defaultdict(list)
    for obj in osmium.FileProcessor(str(osm_path), NODE | WAY).with_locations():
        if not isinstance(obj, Way) or obj.tags.get("highway") not in WALKABLE:
            continue
        name = obj.tags.get("name")
        points = [(node.lon, node.lat) for node in obj.nodes]
        if not name or len(points) < 2:
            continue
        if obj.tags.get("highway") == "service" and name.startswith(_NOT_STREET_NAMES):
            continue
        line = LineString(points)
        if city.intersects(line):
            ways[street_name(name)].append((obj.id, obj.tags.get("name:en"), line))

    return [
        _street(name, place, place_ways)
        for name in sorted(ways)
        for place, place_ways in enumerate(_places(ways[name]))
    ]


def build_streets(
    osm_path: Path, streets_path: Path, neighborhoods_path: Path, out_path: Path
) -> list[dict]:
    """Build the city's streets from an extract and write them as GeoJSON.

    Each street gets its permanent ID and its English name from its row in the street index, and
    the names of the neighborhoods it's in. A street with no row fails the build. Returns the
    streets, as GeoJSON features.
    """
    city = read_city(osm_path)
    streets = read_streets(osm_path, city)
    by_street = place_rows(read_rows(streets_path))
    missing = [street.name for street in streets if (street.name, street.place) not in by_street]
    if missing:
        raise ValueError(
            f"These streets have no row in {streets_path}: {', '.join(missing)}. "
            "Run ./go build-street-index to add them, then check the rows."
        )
    out_path.parent.mkdir(parents=True, exist_ok=True)
    areas = read_neighborhoods(osm_path, neighborhoods_path)
    features = [
        _feature(
            street,
            by_street[street.name, street.place],
            neighborhoods_of(street.geometry, areas),
        )
        for street in streets
    ]
    # The city limit rides along as a member of its own, which apps that only read the features
    # pass over, so the app can tell when you're outside the city.
    collection = {"type": "FeatureCollection", "features": features, "city": _city_limit(city)}
    out_path.write_text(json.dumps(collection, ensure_ascii=False, separators=(",", ":")))
    return features


def _city_limit(city: BaseGeometry) -> dict[str, object]:
    """The city's boundary as a GeoJSON geometry, simplified to within about 10 m, which is all
    telling whether you're in the city needs, and keeps it small."""
    simple = city.simplify(_CITY_TOLERANCE)
    return mapping(shapely.transform(simple, lambda xy: xy.round(_PRECISION)))


def _places(
    ways: list[tuple[int, str | None, LineString]],
) -> list[list[tuple[int, str | None, LineString]]]:
    """Group one name's ways into places, the longest first: ways near each other, directly or
    through other ways."""
    places: list[list[tuple[int, str | None, LineString]]] = []
    for way in ways:
        near = [p for p in places if any(way[2].distance(other[2]) <= _SAME_PLACE for other in p)]
        places = [p for p in places if p not in near] + [[way, *(w for p in near for w in p)]]
    return sorted(places, key=lambda place: -sum(line.length for _, _, line in place))


def _street(name: str, place: int, ways: list[tuple[int, str | None, LineString]]) -> Street:
    # Ways of one street don't always agree on its English name, so take the commonest.
    english = Counter(name_en for _, name_en, _ in ways if name_en).most_common(1)
    merged = linemerge(MultiLineString([line for _, _, line in ways]))
    return Street(
        name=name,
        name_en=english[0][0] if english else None,
        osm_way_ids=sorted(way_id for way_id, _, _ in ways),
        geometry=merged if isinstance(merged, MultiLineString) else MultiLineString([merged]),
        place=place,
    )


def _feature(street: Street, row: dict, neighborhoods: list[str]) -> dict[str, object]:
    geometry = shapely.transform(street.geometry, lambda xy: xy.round(_PRECISION))
    return {
        "type": "Feature",
        "properties": {
            "id": row["id"],
            "name": street.name,
            # Our own English name for the street, not OpenStreetMap's, which is only where a new
            # row's name starts from.
            "name_en": row["name_en"],
            "neighborhoods": neighborhoods,
        },
        "geometry": mapping(geometry),
    }
