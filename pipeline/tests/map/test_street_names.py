from pathlib import Path

import osmium
import pytest
from osmium.osm import WAY
from osmium.osm.mutable import Node, Relation, Way

from derech_agav_pipeline.map.street_names import name_streets
from derech_agav_pipeline.street_index.rows import write_rows
from derech_agav_pipeline.street_shapes.build import TEL_AVIV_YAFO_WIKIDATA

from ..osm_fixture import (
    BIALIK_IN_THE_CITY,
    BILU,
    BILU_WAYS,
    CITY,
    DIZENGOFF_WAYS,
    JABOTINSKY_ACROSS_THE_CITY_LINE,
    write_small_extract,
)


def english_names(path: Path) -> dict[str, set[str | None]]:
    """The `name:en` tags of an extract's named ways, by Hebrew name."""
    names: dict[str, set[str | None]] = {}
    for way in osmium.FileProcessor(str(path), WAY):
        if "name" in way.tags:
            names.setdefault(way.tags["name"], set()).add(way.tags.get("name:en"))
    return names


def street_ids(path: Path) -> dict[int, str | None]:
    """The `street_id` tags of an extract's named ways, by way ID."""
    return {
        way.id: way.tags.get("street_id")
        for way in osmium.FileProcessor(str(path), WAY)
        if "name" in way.tags
    }


@pytest.fixture
def named(fixture_extract: Path, tmp_path: Path) -> Path:
    index = tmp_path / "street-index.json"
    write_rows(
        index,
        [
            {"name_osm": "דיזנגוף", "id": 404, "name_en": "Dizengoff"},
            {"name_osm": "ביאליק", "id": 1137, "name_en": "Bialik"},
            {"name_osm": "נמיר", "id": 1063, "name_en": None},
        ],
    )
    out = tmp_path / "named.osm.pbf"
    name_streets(fixture_extract, index, out)
    return out


def test_our_english_name_replaces_openstreetmaps(named: Path) -> None:
    assert english_names(named)["דיזנגוף"] == {"Dizengoff"}


def test_a_street_openstreetmap_has_no_english_name_for_gets_ours(named: Path) -> None:
    # Both Bialik Streets, the one in the city and the one in the next town.
    assert english_names(named)["ביאליק"] == {"Bialik"}


def test_a_street_we_have_no_english_name_for_has_no_name_to_label_it_with(named: Path) -> None:
    # The map labels a street with its Hebrew name if it has no English one.
    assert "נמיר" not in english_names(named)


def test_a_street_not_in_the_index_keeps_openstreetmaps_name(named: Path) -> None:
    assert english_names(named)["ז'בוטינסקי"] == {"Jabotinsky Street"}


def test_the_ways_of_a_street_in_the_city_get_its_id(named: Path) -> None:
    ids = street_ids(named)

    assert [ids[way] for way in DIZENGOFF_WAYS] == ["404", "404"]
    assert ids[BIALIK_IN_THE_CITY] == "1137"


def test_a_street_of_the_same_name_outside_the_city_gets_no_id(named: Path) -> None:
    bialik_in_the_next_town = BIALIK_IN_THE_CITY + 1

    assert street_ids(named)[bialik_in_the_next_town] is None


def test_a_street_not_in_the_index_gets_no_id(named: Path) -> None:
    assert street_ids(named)[JABOTINSKY_ACROSS_THE_CITY_LINE] is None


def test_each_place_with_the_same_name_gets_the_id_of_its_own_row(tmp_path: Path) -> None:
    extract = tmp_path / "bilu.osm.pbf"
    write_small_extract(extract, BILU_WAYS, BILU)
    index = tmp_path / "street-index.json"
    write_rows(
        index,
        [
            {"name_osm": BILU, "id": 754, "name_en": "Bilu"},
            {"name_osm": BILU, "id": 100200, "name_en": "Bilu"},
        ],
    )
    out = tmp_path / "named.osm.pbf"

    name_streets(extract, index, out)

    assert street_ids(out) == {1: "754", 2: "754", 3: "100200"}


def test_a_street_named_with_hebrew_quote_marks_takes_the_name_of_its_row(tmp_path: Path) -> None:
    extract = tmp_path / "quote-marks.osm.pbf"
    writer = osmium.SimpleWriter(str(extract))
    writer.add_node(Node(id=1, location=(34.770, 32.07), version=1))
    writer.add_node(Node(id=2, location=(34.771, 32.07), version=1))
    # The city's boundary, around it.
    west, south, east, north = CITY
    for node_id, corner in enumerate(
        [(west, south), (east, south), (east, north), (west, north)], 3
    ):
        writer.add_node(Node(id=node_id, location=corner, version=1))
    tags = {"highway": "footway", "name": "הטיילת ע״ש שלמה להט"}
    writer.add_way(Way(id=1, nodes=[1, 2], tags=tags, version=1))
    writer.add_way(Way(id=2, nodes=[3, 4, 5, 6, 3], version=1))
    boundary = {
        "type": "boundary",
        "boundary": "administrative",
        "wikidata": TEL_AVIV_YAFO_WIKIDATA,
    }
    writer.add_relation(Relation(id=1, members=[("w", 2, "outer")], tags=boundary, version=1))
    writer.close()
    index = tmp_path / "street-index.json"
    write_rows(
        index,
        [{"name_osm": 'הטיילת ע"ש שלמה להט', "id": 100001, "name_en": "Shlomo Lahat Promenade"}],
    )
    out = tmp_path / "named.osm.pbf"

    name_streets(extract, index, out)

    # Its Hebrew name stays as OpenStreetMap writes it.
    assert english_names(out) == {"הטיילת ע״ש שלמה להט": {"Shlomo Lahat Promenade"}}


def test_leaves_everything_else_as_it_was(fixture_extract: Path, named: Path) -> None:
    def everything_but_names(path: Path) -> list[tuple[str, int, dict[str, str]]]:
        return [
            (
                obj.type_str(),
                obj.id,
                {t.k: t.v for t in obj.tags if t.k not in ("name", "name:en", "street_id")},
            )
            for obj in osmium.FileProcessor(str(path))
        ]

    assert everything_but_names(named) == everything_but_names(fixture_extract)
