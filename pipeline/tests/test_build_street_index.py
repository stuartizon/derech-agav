import json
from pathlib import Path

from derech_agav_pipeline.street_index.build import gone_streets, report
from derech_agav_pipeline.street_index.rows import write_rows

HERZL = {
    "street": "הרצל",
    "id": 461,
    "register_name": "הרצל",
    "id_matched_by": "same name",
    "guide_entry": "הרצל, בנימין זאב",
    "guide_entry_matched_by": "similar name",
    "name_en": "Herzl",
    "name_en_from": "OpenStreetMap",
    "checked": True,
}
NEW = {
    "street": "ההשכלה",
    "id": 100001,
    "register_name": None,
    "id_matched_by": "own",
    "guide_entry": None,
    "guide_entry_matched_by": "none",
    "name_en": "HaHaskala Street",
    "name_en_from": "OpenStreetMap",
    "checked": False,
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
    assert "`checked`" in text
    assert "English names" in text


def test_reports_nothing_to_do_when_no_streets_are_new_or_gone() -> None:
    assert report([], []) == ""
