"""A tiny hand-made OpenStreetMap extract of a made-up bit of Tel Aviv, for tests."""

from pathlib import Path

import osmium
from osmium.osm.mutable import Node, Way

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
    way(
        nodes((DIZENGOFF[0], DIZENGOFF[1] - 0.004), (DIZENGOFF[0], DIZENGOFF[1] + 0.004)),
        highway="residential",
        name="דיזנגוף",
        **{"name:en": "Dizengoff Street"},
    )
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
    writer = osmium.SimpleWriter(str(path))
    for node in node_list:
        writer.add_node(node)
    for item in way_list:
        writer.add_way(item)
    writer.close()


if __name__ == "__main__":
    import sys

    out = Path(sys.argv[1])
    out.parent.mkdir(parents=True, exist_ok=True)
    out.unlink(missing_ok=True)
    write_fixture(out)
    print(f"Wrote {out}")
