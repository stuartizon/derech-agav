import json
from pathlib import Path

import osmium
import pytest
from osmium.osm.mutable import Node, Way
from shapely.geometry import box, shape

from derech_agav_pipeline.street_index.build import build_street_index
from derech_agav_pipeline.street_index.rows import read_rows, write_rows
from derech_agav_pipeline.street_shapes.build import Street, build_streets, read_city, read_streets

from ..osm_fixture import (
    BIALIK_IN_THE_CITY,
    BILU,
    BILU_WAYS,
    CITY,
    DIZENGOFF_WAYS,
    JABOTINSKY_ACROSS_THE_CITY_LINE,
    write_small_extract,
)

BILU_ROW = {"name_osm": BILU, "id": 754, "story": 91, "name_en": "Bilu"}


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


def test_ways_whose_names_differ_only_in_hebrew_or_plain_quote_marks_make_one_street(
    tmp_path: Path,
) -> None:
    # One promenade's ways are tagged with a plain quote mark on some pieces and a Hebrew
    # gershayim on others, and a plain apostrophe or a Hebrew geresh.
    path = tmp_path / "quote-marks.osm.pbf"
    writer = osmium.SimpleWriter(str(path))
    for node_id, lon in enumerate([34.770, 34.771, 34.772, 34.773], start=1):
        writer.add_node(Node(id=node_id, location=(lon, 32.07), version=1))
    for way_id, name in [(1, 'הטיילת ע"ש שלמה להט'), (2, "הטיילת ע״ש שלמה להט"), (3, "ז׳בוטינסקי")]:
        tags = {"highway": "footway", "name": name}
        writer.add_way(Way(id=way_id, nodes=[way_id, way_id + 1], tags=tags, version=1))
    writer.close()

    streets = read_streets(path, box(*CITY))

    assert [(street.name, street.osm_way_ids) for street in streets] == [
        ('הטיילת ע"ש שלמה להט', [1, 2]),
        ("ז'בוטינסקי", [3]),
    ]


def test_ways_with_the_same_name_far_apart_make_separate_places_the_longest_first(
    tmp_path: Path,
) -> None:
    path = tmp_path / "bilu.osm.pbf"
    write_small_extract(path, BILU_WAYS, BILU)

    streets = read_streets(path, read_city(path))

    assert [(street.name, street.place, street.osm_way_ids) for street in streets] == [
        (BILU, 0, [1, 2]),
        (BILU, 1, [3]),
    ]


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


def build_index(fixture_extract: Path, tmp_path: Path, rows: list[dict]) -> tuple[Path, list[dict]]:
    """Build the fixture's street index from these rows, and return it and its new rows."""
    register = tmp_path / "street-register.json"
    register.write_text(
        json.dumps({"rows": [{"code": 404, "official_code": 404, "name": "דיזנגוף"}]})
    )
    guide = tmp_path / "street-guide.json"
    guide.write_text(
        json.dumps(
            {
                "entries": [
                    {
                        "id": 460,
                        "name": "דיזנגוף, מאיר",
                        "other_names": [],
                        "see": None,
                        "text": "T.",
                    }
                ]
            }
        )
    )
    street_index = tmp_path / "street-index.json"
    write_rows(street_index, rows)
    new = build_street_index(fixture_extract, register, guide, street_index)
    return street_index, new


def no_neighborhoods(tmp_path: Path) -> Path:
    """An empty list of neighborhoods."""
    path = tmp_path / "neighborhoods.json"
    path.write_text("[]")
    return path


def build(fixture_extract: Path, tmp_path: Path, rows: list[dict]) -> Path:
    """Build the fixture's street shapes with these rows, and any new streets', and return them."""
    street_index, _ = build_index(fixture_extract, tmp_path, rows)
    out = tmp_path / "streets.geojson"
    build_streets(fixture_extract, street_index, no_neighborhoods(tmp_path), out)
    return out


def test_writes_the_streets_as_geojson(fixture_extract: Path, tmp_path: Path) -> None:
    out = build(fixture_extract, tmp_path, [])

    collection = json.loads(out.read_text())
    assert collection["type"] == "FeatureCollection"
    features = collection["features"]
    # Sorted by name, so the file only changes when the streets do.
    names = [feature["properties"]["name"] for feature in features]
    assert names == sorted(names)
    dizengoff = next(f for f in features if f["properties"]["name"] == "דיזנגוף")
    # Only what the app reads.
    assert dizengoff["properties"] == {
        "id": 404,
        "name": "דיזנגוף",
        "name_en": "Dizengoff Street",
        "neighborhoods": [],
    }
    assert dizengoff["geometry"] == {
        "type": "MultiLineString",
        "coordinates": [[[34.774, 32.074], [34.774, 32.078], [34.774, 32.082]]],
    }


def test_writes_the_city_limit_for_the_app_to_tell_when_you_re_outside(
    fixture_extract: Path, tmp_path: Path
) -> None:
    out = build(fixture_extract, tmp_path, [])

    city = shape(json.loads(out.read_text())["city"])
    assert city.geom_type in ("Polygon", "MultiPolygon")
    assert city.bounds == pytest.approx(CITY)


def test_gives_each_street_the_id_in_its_row(fixture_extract: Path, tmp_path: Path) -> None:
    bialik = {"name_osm": "ביאליק", "id": 1234, "story": None, "name_en": "Bialik"}

    out = build(fixture_extract, tmp_path, [bialik])

    features = json.loads(out.read_text())["features"]
    ids = {f["properties"]["name"]: f["properties"]["id"] for f in features}
    assert ids["ביאליק"] == 1234


def test_gives_each_street_the_english_name_in_its_row(
    fixture_extract: Path, tmp_path: Path
) -> None:
    # OpenStreetMap has no English name for Bialik, and calls Dizengoff "Dizengoff Street".
    bialik = {"name_osm": "ביאליק", "id": 1234, "story": None, "name_en": "Bialik"}
    dizengoff = {**bialik, "name_osm": "דיזנגוף", "id": 404, "name_en": "Dizengoff"}

    out = build(fixture_extract, tmp_path, [bialik, dizengoff])

    features = json.loads(out.read_text())["features"]
    names_en = {f["properties"]["name"]: f["properties"]["name_en"] for f in features}
    assert names_en["ביאליק"] == "Bialik"
    assert names_en["דיזנגוף"] == "Dizengoff"


def test_adds_rows_for_new_streets(fixture_extract: Path, tmp_path: Path) -> None:
    street_index, new = build_index(fixture_extract, tmp_path, [])

    rows = {row["name_osm"]: row for row in read_rows(street_index)}
    assert set(rows) == {"דיזנגוף", "נמיר", "ביאליק", "ז'בוטינסקי", "ההשכלה"}
    assert rows["דיזנגוף"] == {
        "name_osm": "דיזנגוף",
        "id": 404,
        "story": 460,
        "name_en": "Dizengoff Street",
        # Only the surname is in the street's name, so the entry needs checking.
        "draft": True,
    }
    assert [n["name_osm"] for n in new] == list(rows)
    dizengoff = next(n for n in new if n["name_osm"] == "דיזנגוף")
    assert dizengoff["story_matched_by"] == "similar name"


def test_keeps_the_rows_already_in_the_street_index(fixture_extract: Path, tmp_path: Path) -> None:
    bialik = {"name_osm": "ביאליק", "id": 1234, "story": None, "name_en": "Bialik"}

    street_index, new = build_index(fixture_extract, tmp_path, [bialik])

    assert bialik in read_rows(street_index)
    assert "ביאליק" not in {row["name_osm"] for row in new}


def test_street_shapes_only_read_the_street_index(fixture_extract: Path, tmp_path: Path) -> None:
    street_index = tmp_path / "street-index.json"
    write_rows(street_index, [])

    with pytest.raises(ValueError, match="build-street-index") as error:
        build_streets(
            fixture_extract, street_index, no_neighborhoods(tmp_path), tmp_path / "streets.geojson"
        )

    assert "ההשכלה" in str(error.value)
    assert read_rows(street_index) == []


def test_gives_each_place_with_the_same_name_its_own_row_in_order_of_id(tmp_path: Path) -> None:
    extract = tmp_path / "bilu.osm.pbf"
    write_small_extract(extract, BILU_WAYS, BILU)
    street_index = tmp_path / "street-index.json"
    # The longest place keeps the lower ID, from the register.
    write_rows(street_index, [{**BILU_ROW, "id": 100200}, BILU_ROW])
    out = tmp_path / "streets.geojson"

    build_streets(extract, street_index, no_neighborhoods(tmp_path), out)

    features = json.loads(out.read_text())["features"]
    assert [f["properties"]["id"] for f in features] == [754, 100200]
    # Ways 1 and 2 make the longer place, way 3 the shorter one.
    lengths = [shape(f["geometry"]).length for f in features]
    assert lengths[0] > lengths[1]


def test_adds_a_row_with_an_id_of_our_own_for_a_new_place_with_the_same_name(
    tmp_path: Path,
) -> None:
    extract = tmp_path / "bilu.osm.pbf"
    write_small_extract(extract, BILU_WAYS, BILU)
    register = tmp_path / "street-register.json"
    register.write_text(json.dumps({"rows": [{"code": 754, "official_code": 754, "name": BILU}]}))
    guide = tmp_path / "street-guide.json"
    guide.write_text(json.dumps({"entries": []}))
    street_index = tmp_path / "street-index.json"
    write_rows(street_index, [{**BILU_ROW, "id": 100005, "name_osm": "אחר"}, BILU_ROW])

    new = build_street_index(extract, register, guide, street_index)

    # It tells the same story, by the same name, so there's nothing to check.
    added = {**BILU_ROW, "id": 100006}
    assert added in read_rows(street_index)
    assert [{k: row[k] for k in added} for row in new] == [added]
    assert new[0]["id_matched_by"] == "another place with the same name"
