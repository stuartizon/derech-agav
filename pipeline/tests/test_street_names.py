from pathlib import Path

import osmium
import pytest
from osmium.osm import WAY

from derech_agav_pipeline.map.street_names import name_streets
from derech_agav_pipeline.street_index import write_rows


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
            {"street": "דיזנגוף", "name_en": "Dizengoff"},
            {"street": "ביאליק", "name_en": "Bialik"},
            {"street": "נמיר", "name_en": None},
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


def test_leaves_everything_else_as_it_was(fixture_extract: Path, named: Path) -> None:
    def everything_but_english_names(path: Path) -> list[tuple[str, int, dict[str, str]]]:
        return [
            (obj.type_str(), obj.id, {t.k: t.v for t in obj.tags if t.k != "name:en"})
            for obj in osmium.FileProcessor(str(path))
        ]

    assert everything_but_english_names(named) == everything_but_english_names(fixture_extract)
