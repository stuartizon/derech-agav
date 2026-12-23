import json
from pathlib import Path

import osmium
import pytest
from osmium.osm.mutable import Node, Relation, Way
from shapely.geometry import LineString, MultiLineString, box

from derech_agav_pipeline.street_index.rows import write_rows
from derech_agav_pipeline.street_shapes.build import build_streets
from derech_agav_pipeline.street_shapes.neighborhoods import (
    neighborhoods_of,
    read_neighborhoods,
    streets_in_each,
)

from ..osm_fixture import write_small_extract

# Two neighborhoods side by side, which meet at longitude 34.780, and a third above them.
WEST = box(34.770, 32.060, 34.780, 32.070)
EAST = box(34.780, 32.060, 34.790, 32.070)
NORTH = box(34.770, 32.070, 34.790, 32.080)
AREAS = {"East": EAST, "North": NORTH, "West": WEST}


def street(*points: tuple[float, float]) -> MultiLineString:
    return MultiLineString([LineString(points)])


def test_a_street_is_in_the_neighborhood_it_runs_through() -> None:
    assert neighborhoods_of(street((34.772, 32.065), (34.776, 32.065)), AREAS) == ["West"]


def test_a_long_street_is_in_every_neighborhood_it_runs_through() -> None:
    long = street((34.772, 32.062), (34.788, 32.062), (34.788, 32.078))

    assert neighborhoods_of(long, AREAS) == ["East", "North", "West"]


def test_a_long_street_that_only_pokes_into_a_neighborhood_is_not_in_it() -> None:
    # About 750 m in the west, and 50 m in the east.
    assert neighborhoods_of(street((34.772, 32.065), (34.7805, 32.065)), AREAS) == ["West"]


def test_a_short_street_is_in_a_neighborhood_with_a_good_part_of_it() -> None:
    # About 95 m, half on each side.
    short = street((34.7795, 32.065), (34.7805, 32.065))

    assert neighborhoods_of(short, AREAS) == ["East", "West"]


def test_a_street_along_the_line_between_two_neighborhoods_is_in_both() -> None:
    assert neighborhoods_of(street((34.780, 32.062), (34.780, 32.066)), AREAS) == ["East", "West"]


def test_a_street_can_be_in_no_neighborhood() -> None:
    assert neighborhoods_of(street((34.795, 32.065), (34.798, 32.065)), AREAS) == []


def write_areas(path: Path) -> None:
    """Write an extract with the west neighborhood as a way, the east one as a relation, and the
    north one as an industrial zone."""
    writer = osmium.SimpleWriter(str(path))
    corners = {}
    for i, area in enumerate([WEST, EAST, NORTH]):
        west, south, east, north = area.bounds
        points = [(west, south), (east, south), (east, north), (west, north)]
        corners[i] = [i * 10 + n for n in range(1, 5)]
        for node_id, point in zip(corners[i], points, strict=True):
            writer.add_node(Node(id=node_id, location=point, version=1))
    place = {"place": "suburb"}
    writer.add_way(Way(id=5, nodes=[*corners[0], corners[0][0]], tags=place, version=1))
    writer.add_way(Way(id=6, nodes=[*corners[1], corners[1][0]], version=1))
    zone = {"landuse": "industrial"}
    writer.add_way(Way(id=7, nodes=[*corners[2], corners[2][0]], tags=zone, version=1))
    tags = {"type": "multipolygon", **place}
    writer.add_relation(Relation(id=5, members=[("w", 6, "outer")], tags=tags, version=1))
    writer.close()


def write_list(path: Path, neighborhoods: dict[str, list[str]]) -> Path:
    path.write_text(json.dumps([{"name": n, "osm": ids} for n, ids in neighborhoods.items()]))
    return path


def test_reads_each_neighborhood_s_area_from_a_way_or_a_relation(tmp_path: Path) -> None:
    write_areas(tmp_path / "areas.osm.pbf")
    names = write_list(tmp_path / "names.json", {"West": ["way/5"], "East": ["relation/5"]})

    areas = read_neighborhoods(tmp_path / "areas.osm.pbf", names)

    assert {name: area.bounds for name, area in areas.items()} == {
        "West": WEST.bounds,
        "East": EAST.bounds,
    }


def test_reads_a_neighborhood_mapped_as_an_industrial_zone(tmp_path: Path) -> None:
    write_areas(tmp_path / "areas.osm.pbf")
    names = write_list(tmp_path / "names.json", {"North": ["way/7"]})

    areas = read_neighborhoods(tmp_path / "areas.osm.pbf", names)

    assert areas["North"].bounds == NORTH.bounds


def test_joins_the_areas_of_a_neighborhood_openstreetmap_has_in_parts(tmp_path: Path) -> None:
    write_areas(tmp_path / "areas.osm.pbf")
    names = write_list(tmp_path / "names.json", {"South": ["way/5", "relation/5"]})

    areas = read_neighborhoods(tmp_path / "areas.osm.pbf", names)

    assert areas["South"].bounds == (34.770, 32.060, 34.790, 32.070)


def test_fails_when_a_neighborhood_has_left_openstreetmap(tmp_path: Path) -> None:
    write_areas(tmp_path / "areas.osm.pbf")
    names = write_list(tmp_path / "names.json", {"West": ["way/5"], "Gone": ["way/99"]})

    with pytest.raises(ValueError, match="Gone.*way/99"):
        read_neighborhoods(tmp_path / "areas.osm.pbf", names)


def test_the_street_shapes_say_which_neighborhoods_each_street_is_in(tmp_path: Path) -> None:
    extract = tmp_path / "extract.osm.pbf"
    # The extract's only area is the city's boundary, relation 1, so make it a neighborhood too.
    write_small_extract(extract, {1: [(34.770, 32.060), (34.770, 32.065)]}, "ביאליק")
    index = tmp_path / "street-index.json"
    write_rows(index, [{"name_osm": "ביאליק", "id": 7, "story": 3, "name_en": "Bialik"}])
    names = write_list(tmp_path / "names.json", {"Everywhere": ["relation/1"]})
    out = tmp_path / "streets.geojson"

    build_streets(extract, index, names, out)

    [feature] = json.loads(out.read_text())["features"]
    assert feature["properties"]["neighborhoods"] == ["Everywhere"]


def test_counts_the_streets_with_a_story_in_each_neighborhood() -> None:
    def feature(name: str, neighborhoods: list[str], street_id: int) -> dict:
        properties = {"id": street_id, "name_en": name, "neighborhoods": neighborhoods}
        return {"properties": properties}

    features = [
        feature("Dizengoff", ["North", "West"], 1),
        feature("Bialik", ["West"], 2),
        feature("1096", ["West"], 3),
        feature("Bilu", [], 4),
    ]

    report = streets_in_each(features, with_story={1, 2, 4}, names=["East", "North", "West"])

    assert report == {
        "East": [],
        "North": ["Dizengoff"],
        "West": ["Bialik", "Dizengoff"],
        None: ["Bilu"],
    }
