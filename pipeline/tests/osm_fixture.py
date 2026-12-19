"""A tiny hand-made OpenStreetMap extract of a made-up bit of Tel Aviv, for tests."""

from pathlib import Path

import osmium
from osmium.osm.mutable import Node, Relation, Way

from derech_agav_pipeline.street_index.rows import write_rows
from derech_agav_pipeline.street_shapes.build import TEL_AVIV_YAFO_WIKIDATA

# The coastline runs north to south along this longitude, so the land (on the
# left of the way, by OpenStreetMap convention) is to the east.
COAST_LON = 34.765

# Points used by the tests.
DIZENGOFF = (34.774, 32.078)
FOOTPATH = (34.781, 32.071)
PARK = (34.786, 32.086)
BUILDING = (34.778, 32.082)
POND = (34.792, 32.090)
BEACH = (34.767, 32.074)
SEA = (34.755, 32.080)
INLAND = (34.840, 32.120)

# Tel Aviv-Yafo's municipal boundary, as west, south, east, north. Inside the map's
# area but smaller than it, as the real one is.
CITY = (34.760, 32.050, 34.800, 32.110)

# The fixture's street index: each street's ID, which the app colors walked streets in by, and
# our English name for it, which the map labels it with. Only the columns the map reads.
STREET_INDEX = [
    {"name_osm": "דיזנגוף", "id": 404, "name_en": "Dizengoff"},
    {"name_osm": "ביאליק", "id": 1137, "name_en": "Bialik"},
    {"name_osm": "ז'בוטינסקי", "id": 456, "name_en": "Ze'ev Jabotinsky"},
    {"name_osm": "נמיר", "id": 1063, "name_en": None},
]

# Way IDs used by the street tests.
DIZENGOFF_WAYS = [102, 103]
BIALIK_IN_THE_CITY = 111
JABOTINSKY_ACROSS_THE_CITY_LINE = 113


def write_fixture(path: Path) -> None:
    """Write the fixture extract to `path` as an .osm.pbf file."""
    # Planetiler needs nodes before ways, so collect both and write them at the end.
    node_list: list[Node] = []
    way_list: list[Way] = []
    next_id = 1

    def nodes(*points: tuple[float, float]) -> list[int]:
        nonlocal next_id
        ids = []
        for lon, lat in points:
            node_list.append(Node(id=next_id, location=(lon, lat), version=1))
            ids.append(next_id)
            next_id += 1
        return ids

    def ring(lon: float, lat: float, half: float) -> list[int]:
        ids = nodes(
            (lon - half, lat - half),
            (lon + half, lat - half),
            (lon + half, lat + half),
            (lon - half, lat + half),
        )
        return [*ids, ids[0]]

    way_id = 100

    def way(node_ids: list[int], **tags: str) -> int:
        nonlocal way_id
        way_id += 1
        way_list.append(Way(id=way_id, nodes=node_ids, tags=tags, version=1))
        return way_id

    way(nodes((COAST_LON, 32.30), (COAST_LON, 31.90)), natural="coastline")
    # Dizengoff is split into two ways, as long streets are.
    south, middle, north = nodes(
        (DIZENGOFF[0], DIZENGOFF[1] - 0.004), DIZENGOFF, (DIZENGOFF[0], DIZENGOFF[1] + 0.004)
    )
    for node_ids in ([south, middle], [middle, north]):
        way(node_ids, highway="residential", name="דיזנגוף", **{"name:en": "Dizengoff Street"})
    way(
        nodes((34.770, 32.100), (34.800, 32.100)),
        highway="primary",
        name="נמיר",
        **{"name:en": "Namir Road"},
    )
    way(
        nodes((FOOTPATH[0] - 0.002, FOOTPATH[1]), (FOOTPATH[0] + 0.002, FOOTPATH[1])),
        highway="footway",
    )
    way(ring(*PARK, 0.003), leisure="park", name="גן מאיר")
    way(ring(*BUILDING, 0.0002), building="yes")
    way(ring(*POND, 0.001), natural="water")
    way(ring(*BEACH, 0.001), natural="beach")
    # Not drawn on the map, so it should be left out.
    way(nodes((34.800, 32.060), (34.810, 32.060)), power="line")
    # Bialik Street in the city, and another Bialik Street in the next town.
    way(nodes((34.772, 32.072), (34.776, 32.072)), highway="residential", name="ביאליק")
    way(nodes((34.812, 32.080), (34.816, 32.080)), highway="residential", name="ביאליק")
    # A road that carries on over the city line.
    way(
        nodes((34.795, 32.105), (34.805, 32.105)),
        highway="secondary",
        name="ז'בוטינסקי",
        **{"name:en": "Jabotinsky Street"},
    )
    # A motorway through the city, which nobody walks along.
    way(nodes((34.790, 32.060), (34.790, 32.100)), highway="motorway", name="איילון")
    # A ramp in a bus station, mapped as a named service road, and a real street
    # that's mapped as a service road too.
    way(nodes((34.778, 32.056), (34.779, 32.056)), highway="service", name="קומה 1")
    way(nodes((34.785, 32.065), (34.786, 32.065)), highway="service", name="ההשכלה")
    # A street that's only planned.
    way(nodes((34.780, 32.060), (34.784, 32.060)), highway="proposed", name="רחוב עתידי")

    west, south_edge, east, north_edge = CITY
    corners = nodes((west, south_edge), (east, south_edge), (east, north_edge), (west, north_edge))
    city_line = way([*corners, corners[0]])
    relation_list = [
        Relation(
            id=1,
            members=[("w", city_line, "outer")],
            tags={
                "type": "boundary",
                "boundary": "administrative",
                "admin_level": "8",
                "name": "תל אביב-יפו",
                "name:en": "Tel Aviv-Yafo",
                "wikidata": TEL_AVIV_YAFO_WIKIDATA,
            },
            version=1,
        )
    ]

    writer = osmium.SimpleWriter(str(path))
    for node in node_list:
        writer.add_node(node)
    for item in way_list:
        writer.add_way(item)
    for relation in relation_list:
        writer.add_relation(relation)
    writer.close()


# Bilu Street, as in the small extract below: two ways near each other, which make one place,
# and a short way 2.5 km away, another place with the same name.
BILU = 'ביל"ו'
BILU_WAYS = {
    1: [(34.770, 32.060), (34.770, 32.065)],
    2: [(34.772, 32.0655), (34.772, 32.068)],
    3: [(34.780, 32.090), (34.780, 32.091)],
}


def write_small_extract(path: Path, ways: dict[int, list[tuple[float, float]]], name: str) -> None:
    """Write an extract of only these residential ways, all with this name, by way ID, and the
    city's boundary around them."""
    writer = osmium.SimpleWriter(str(path))
    node_id = 0
    way_nodes = {}
    for way_id, points in ways.items():
        way_nodes[way_id] = []
        for point in points:
            node_id += 1
            writer.add_node(Node(id=node_id, location=point, version=1))
            way_nodes[way_id].append(node_id)
    west, south, east, north = CITY
    corners = []
    for corner in [(west, south), (east, south), (east, north), (west, north)]:
        node_id += 1
        writer.add_node(Node(id=node_id, location=corner, version=1))
        corners.append(node_id)
    for way_id, nodes in way_nodes.items():
        tags = {"highway": "residential", "name": name}
        writer.add_way(Way(id=way_id, nodes=nodes, tags=tags, version=1))
    city_line = max(ways) + 1
    writer.add_way(Way(id=city_line, nodes=[*corners, corners[0]], version=1))
    boundary = {
        "type": "boundary",
        "boundary": "administrative",
        "wikidata": TEL_AVIV_YAFO_WIKIDATA,
    }
    writer.add_relation(
        Relation(id=1, members=[("w", city_line, "outer")], tags=boundary, version=1)
    )
    writer.close()


def write_fixture_index(path: Path) -> None:
    """Write the fixture's street index to `path`."""
    write_rows(path, STREET_INDEX)


if __name__ == "__main__":
    import sys

    # The extract, then the street index beside it.
    out = Path(sys.argv[1])
    out.parent.mkdir(parents=True, exist_ok=True)
    out.unlink(missing_ok=True)
    write_fixture(out)
    index = out.parent / "street-index.json"
    write_fixture_index(index)
    print(f"Wrote {out} and {index}")
