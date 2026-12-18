from pathlib import Path

import osmium
import pytest
from osmium.osm import WAY
from osmium.osm.mutable import Node, Way

from derech_agav_pipeline.map.street_names import name_streets
from derech_agav_pipeline.street_index.rows import write_rows


def english_names(path: Path) -> dict[str, set[str | None]]:
    """The `name:en` tags of an extract's named ways, by Hebrew name."""
    names: dict[str, set[str | None]] = {}
    for way in osmium.FileProcessor(str(path), WAY):
        if "name" in way.tags:
            names.setdefault(way.tags["name"], set()).add(way.tags.get("name:en"))
    return names


@pytest.fixture
def named(fixture_extract: Path, tmp_path: Path) -> Path:
    index = tmp_path / "street-index.json"
    write_rows(
        index,
        [
            {"name_osm": "דיזנגוף", "name_en": "Dizengoff"},
            {"name_osm": "ביאליק", "name_en": "Bialik"},
            {"name_osm": "נמיר", "name_en": None},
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


def test_a_street_we_have_no_english_name_for_has_none(named: Path) -> None:
    assert english_names(named)["נמיר"] == {None}


def test_a_street_not_in_the_index_keeps_openstreetmaps_name(named: Path) -> None:
    assert english_names(named)["ז'בוטינסקי"] == {"Jabotinsky Street"}


def test_a_street_named_with_hebrew_quote_marks_takes_the_name_of_its_row(tmp_path: Path) -> None:
    extract = tmp_path / "quote-marks.osm.pbf"
    writer = osmium.SimpleWriter(str(extract))
    writer.add_node(Node(id=1, location=(34.770, 32.07), version=1))
    writer.add_node(Node(id=2, location=(34.771, 32.07), version=1))
    tags = {"highway": "footway", "name": "הטיילת ע״ש שלמה להט"}
    writer.add_way(Way(id=1, nodes=[1, 2], tags=tags, version=1))
    writer.close()
    index = tmp_path / "street-index.json"
    write_rows(index, [{"name_osm": 'הטיילת ע"ש שלמה להט', "name_en": "Shlomo Lahat Promenade"}])
    out = tmp_path / "named.osm.pbf"

    name_streets(extract, index, out)

    # Its Hebrew name too, so the app can color it in by the name in the street shapes.
    assert english_names(out) == {'הטיילת ע"ש שלמה להט': {"Shlomo Lahat Promenade"}}


def test_leaves_everything_else_as_it_was(fixture_extract: Path, named: Path) -> None:
    def everything_but_english_names(path: Path) -> list[tuple[str, int, dict[str, str]]]:
        return [
            (obj.type_str(), obj.id, {t.k: t.v for t in obj.tags if t.k != "name:en"})
            for obj in osmium.FileProcessor(str(path))
        ]

    assert everything_but_english_names(named) == everything_but_english_names(fixture_extract)
