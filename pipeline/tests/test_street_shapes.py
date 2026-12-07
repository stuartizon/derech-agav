import json
from pathlib import Path

import osmium
import pytest
from osmium.osm.mutable import Node, Way

from derech_agav_pipeline.street_shapes.build import Street, build_streets, read_city, read_streets

from .osm_fixture import BIALIK_IN_THE_CITY, CITY, DIZENGOFF_WAYS, JABOTINSKY_ACROSS_THE_CITY_LINE


@pytest.fixture(scope="module")
def streets(fixture_extract: Path) -> dict[str, Street]:
    """The fixture's streets, by Hebrew name."""
    city = read_city(fixture_extract)
    return {street.name: street for street in read_streets(fixture_extract, city)}


def test_reads_the_city_boundary(fixture_extract: Path) -> None:
    assert read_city(fixture_extract).bounds == CITY


def test_fails_without_the_city_boundary(tmp_path: Path) -> None:
    path = tmp_path / "no-city.osm.pbf"
    writer = osmium.SimpleWriter(str(path))
    writer.add_node(Node(id=1, location=(34.77, 32.07), version=1))
    writer.add_node(Node(id=2, location=(34.78, 32.07), version=1))
    writer.add_way(Way(id=1, nodes=[1, 2], tags={"highway": "residential"}, version=1))
    writer.close()

    with pytest.raises(ValueError, match="Tel Aviv-Yafo"):
        read_city(path)


def test_ways_with_the_same_name_make_one_street(streets: dict[str, Street]) -> None:
    dizengoff = streets["דיזנגוף"]

    assert dizengoff.osm_way_ids == DIZENGOFF_WAYS
    # The two ways join end to end, so they make one line.
    assert len(dizengoff.geometry.geoms) == 1


def test_streets_have_hebrew_and_english_names(streets: dict[str, Street]) -> None:
    assert streets["דיזנגוף"].name_en == "Dizengoff Street"
    assert streets["ביאליק"].name_en is None


def test_has_only_named_streets_people_walk_along(streets: dict[str, Street]) -> None:
    # Not the unnamed footpath, the motorway, the bus station ramp, the planned street or
    # the park.
    assert set(streets) == {"דיזנגוף", "נמיר", "ביאליק", "ז'בוטינסקי", "ההשכלה"}


def test_leaves_out_ways_outside_the_city(streets: dict[str, Street]) -> None:
    assert streets["ביאליק"].osm_way_ids == [BIALIK_IN_THE_CITY]


def test_keeps_a_way_across_the_city_line_whole(streets: dict[str, Street]) -> None:
    jabotinsky = streets["ז'בוטינסקי"]

    assert jabotinsky.osm_way_ids == [JABOTINSKY_ACROSS_THE_CITY_LINE]
    assert jabotinsky.geometry.bounds[2] == pytest.approx(34.805)


def test_writes_the_streets_as_geojson(fixture_extract: Path, tmp_path: Path) -> None:
    out = tmp_path / "streets.geojson"

    build_streets(fixture_extract, out, ids={"דיזנגוף": 404})

    collection = json.loads(out.read_text())
    assert collection["type"] == "FeatureCollection"
    features = collection["features"]
    # Sorted by name, so the file only changes when the streets do.
    names = [feature["properties"]["name"] for feature in features]
    assert names == sorted(names)
    dizengoff = next(f for f in features if f["properties"]["name"] == "דיזנגוף")
    assert dizengoff["properties"] == {
        "id": 404,
        "name": "דיזנגוף",
        "name_en": "Dizengoff Street",
        "osm_way_ids": DIZENGOFF_WAYS,
    }
    assert dizengoff["geometry"] == {
        "type": "MultiLineString",
        "coordinates": [[[34.774, 32.074], [34.774, 32.078], [34.774, 32.082]]],
    }


def test_leaves_the_id_empty_for_a_street_not_in_the_id_register(
    fixture_extract: Path, tmp_path: Path
) -> None:
    out = tmp_path / "streets.geojson"

    build_streets(fixture_extract, out, ids={})

    features = json.loads(out.read_text())["features"]
    assert {feature["properties"]["id"] for feature in features} == {None}
