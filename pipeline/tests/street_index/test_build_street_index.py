import json
from pathlib import Path

from derech_agav_pipeline.street_index.build import gone_streets, report
from derech_agav_pipeline.street_index.rows import write_rows

HERZL = {"id": 461, "name_osm": "הרצל", "story": 532, "name_en": "Herzl"}
# A new street's row, with how it was matched, for the report.
NEW = {
    "name_osm": "ההשכלה",
    "id": 100001,
    "story": None,
    "name_en": "HaHaskala Street",
    "draft": True,
    "register_name": None,
    "story_name": None,
    "id_matched_by": "own",
    "story_matched_by": "none",
}


def shapes(path: Path, names: list[str]) -> Path:
    """Street shapes with only these street names, as the last published ones would be."""
    features = [{"type": "Feature", "properties": {"name": name}} for name in names]
    path.write_text(json.dumps({"type": "FeatureCollection", "features": features}))
    return path


def test_lists_the_rows_of_streets_no_longer_in_the_extract(
    fixture_extract: Path, tmp_path: Path
) -> None:
    index = tmp_path / "street-index.json"
    write_rows(index, [HERZL])
    previous = shapes(tmp_path / "previous.geojson", ["דיזנגוף", "הרצל"])

    assert gone_streets(fixture_extract, previous, index) == [HERZL]


def test_doesnt_list_a_street_whose_id_a_street_in_the_extract_has(
    fixture_extract: Path, tmp_path: Path
) -> None:
    # Respelled in OpenStreetMap, and the new spelling's row already found the same ID.
    old = {"id": 404, "name_osm": "דיזנגופ", "story": None, "name_en": "Dizengoff"}
    new = {**old, "name_osm": "דיזנגוף"}
    index = tmp_path / "street-index.json"
    write_rows(index, [old, new])
    previous = shapes(tmp_path / "previous.geojson", ["דיזנגופ"])

    assert gone_streets(fixture_extract, previous, index) == []


def test_doesnt_list_streets_that_were_already_gone(fixture_extract: Path, tmp_path: Path) -> None:
    index = tmp_path / "street-index.json"
    write_rows(index, [HERZL])
    previous = shapes(tmp_path / "previous.geojson", ["דיזנגוף"])

    assert gone_streets(fixture_extract, previous, index) == []


def test_reports_each_new_street_and_each_gone_one_with_what_to_do() -> None:
    text = report([NEW], [HERZL])

    assert "ההשכלה" in text
    assert "100001" in text
    assert "HaHaskala Street" in text
    assert "הרצל" in text
    assert "461" in text
    assert "`draft`" in text
    assert "English names" in text


def test_reports_a_new_street_s_story_by_its_id_and_heading() -> None:
    text = report([{**NEW, "story": 532, "story_name": "הרצל, בנימין זאב"}], [])

    assert "532 (הרצל, בנימין זאב)" in text


def test_reports_nothing_to_do_when_no_streets_are_new_or_gone() -> None:
    assert report([], []) == ""
