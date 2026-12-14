"""Build the street shapes the app matches your location against.

A street, here, is every OpenStreetMap way in Tel Aviv-Yafo with the same Hebrew
name. Long streets are split into many ways in OpenStreetMap, at junctions and
wherever their tags change, so the ways are grouped back together by name. Names that differ
only in Hebrew or plain quote marks (ע״ש or ע"ש) are the same name.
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

from ..street_index import add_rows, read_rows, street_name, write_rows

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

# Coordinates are written to 6 decimal places, about 10 cm, which is plenty for GPS.
_PRECISION = 6


@dataclass(frozen=True)
class Street:
    """A named street: every OpenStreetMap way in the city with that Hebrew name."""

    name: str
    name_en: str | None
    osm_way_ids: list[int]
    geometry: MultiLineString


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
    """Read the named, walkable streets in `city`, sorted by Hebrew name.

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

    return [_street(name, ways[name]) for name in sorted(ways)]


def build_streets(
    osm_path: Path,
    register_path: Path,
    guide_path: Path,
    streets_path: Path,
    out_path: Path,
    add_new_streets: bool = False,
) -> tuple[list[Street], list[dict]]:
    """Build the city's streets from an extract and write them as GeoJSON.

    Each street gets its permanent ID, its story's guide entry and its English name from its row
    in the street index. A street with no row
    fails the build, unless `add_new_streets` is set: then it gets a new row there, from the
    street register and the street guide, to check by hand. Returns the streets and the new
    rows.
    """
    streets = read_streets(osm_path, read_city(osm_path))
    old = read_rows(streets_path)
    known = {row["street"] for row in old}
    missing = [street.name for street in streets if street.name not in known]
    if missing and not add_new_streets:
        raise ValueError(
            f"These streets have no row in {streets_path}: {', '.join(missing)}. "
            "Run ./go build-street-shapes --add-new-streets to add them, then check the rows."
        )
    rows = old
    if missing:
        register = json.loads(register_path.read_text())["rows"]
        entries = json.loads(guide_path.read_text())["entries"]
        rows = add_rows(
            {s.name: s.geometry for s in streets},
            {s.name: s.name_en for s in streets},
            register,
            entries,
            old,
        )
        write_rows(streets_path, rows)

    by_street = {row["street"]: row for row in rows}
    out_path.parent.mkdir(parents=True, exist_ok=True)
    features = [_feature(street, by_street[street.name]) for street in streets]
    collection = {"type": "FeatureCollection", "features": features}
    out_path.write_text(json.dumps(collection, ensure_ascii=False, separators=(",", ":")))
    return streets, [row for row in rows if row["street"] not in known]


def _street(name: str, ways: list[tuple[int, str | None, LineString]]) -> Street:
    # Ways of one street don't always agree on its English name, so take the commonest.
    english = Counter(name_en for _, name_en, _ in ways if name_en).most_common(1)
    merged = linemerge(MultiLineString([line for _, _, line in ways]))
    return Street(
        name=name,
        name_en=english[0][0] if english else None,
        osm_way_ids=sorted(way_id for way_id, _, _ in ways),
        geometry=merged if isinstance(merged, MultiLineString) else MultiLineString([merged]),
    )


def _feature(street: Street, row: dict) -> dict[str, object]:
    geometry = shapely.transform(street.geometry, lambda xy: xy.round(_PRECISION))
    return {
        "type": "Feature",
        "properties": {
            "id": row["id"],
            # The key of the street guide entry that tells the street's story, if it has one.
            # The app looks the story up in the translated guide by this key.
            "story": row["guide_entry"],
            "name": street.name,
            # Our own English name for the street, not OpenStreetMap's, which is only where a new
            # row's name starts from.
            "name_en": row["name_en"],
            "osm_way_ids": street.osm_way_ids,
        },
        "geometry": mapping(geometry),
    }
