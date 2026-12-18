"""Tests for adding rows for new streets to the street index."""

from pathlib import Path

from shapely.geometry import LineString, MultiLineString

from derech_agav_pipeline.street_index.ids import FIRST_OWN_ID
from derech_agav_pipeline.street_index.rows import add_rows, read_rows, write_rows


def line(x: float) -> MultiLineString:
    """A short north-south street at longitude 34.77 + `x`, in degrees."""
    return MultiLineString([LineString([(34.77 + x, 32.08), (34.77 + x, 32.081)])])


def register_row(code: int, name: str) -> dict:
    return {"code": code, "official_code": code, "name": name}


def entry(name: str) -> dict:
    return {"name": name, "other_names": [], "see": None, "text": "Text."}


REGISTER = [register_row(404, "דיזנגוף"), register_row(1103, "שדרות רוטשילד")]
ENTRIES = [entry("דיזנגוף"), entry("רוטשילד, בנימין אדמונד דה, הברון")]
DIZENGOFF = {
    "street": "דיזנגוף",
    "id": 404,
    "register_name": "דיזנגוף",
    "id_matched_by": "same name",
    "guide_entry": "דיזנגוף",
    "guide_entry_matched_by": "by hand",
    "name_en": "Dizengoff",
    "name_en_from": "by hand",
    "checked": True,
}

# The streets' English names in OpenStreetMap.
NAMES_EN = {"דיזנגוף": "Dizengoff Street", "רוטשילד": "Rothschild Boulevard"}


def test_keeps_the_rows_already_there() -> None:
    # Including the row for a street that's no longer in OpenStreetMap.
    gone = {**DIZENGOFF, "street": "רחוב שנעלם", "id": FIRST_OWN_ID, "register_name": None}

    rows = add_rows({"דיזנגוף": line(0)}, NAMES_EN, REGISTER, ENTRIES, [DIZENGOFF, gone])

    assert rows == [DIZENGOFF, gone]


def test_fills_in_a_new_street_whose_names_are_the_same() -> None:
    rows = add_rows({"דיזנגוף": line(0)}, NAMES_EN, REGISTER, ENTRIES, [])

    assert rows == [
        {
            "street": "דיזנגוף",
            "id": 404,
            "register_name": "דיזנגוף",
            "id_matched_by": "same name",
            "guide_entry": "דיזנגוף",
            "guide_entry_matched_by": "same name",
            "name_en": "Dizengoff Street",
            "name_en_from": "OpenStreetMap",
            "checked": True,
        }
    ]


def test_leaves_a_new_street_with_no_english_name_for_a_person_to_check() -> None:
    register = [*REGISTER, register_row(4031, "רח 1019"), register_row(1137, "ביאליק")]
    entries = [*ENTRIES, entry("ביאליק")]

    rows = add_rows({"ביאליק": line(0), "1019": line(0.01)}, NAMES_EN, register, entries, [])

    by_street = {row["street"]: row for row in rows}
    assert by_street["ביאליק"]["name_en"] is None
    assert by_street["ביאליק"]["name_en_from"] == "none"
    assert by_street["ביאליק"]["checked"] is False
    # A numbered street's number is the same in English.
    assert by_street["1019"]["name_en"] is None
    assert by_street["1019"]["name_en_from"] == "none"


def test_leaves_anything_less_sure_for_a_person_to_check() -> None:
    rows = add_rows(
        {"רוטשילד": line(0), "גשר יהודית": line(0.01)}, NAMES_EN, REGISTER, ENTRIES, [DIZENGOFF]
    )

    # Sorted by street.
    assert rows == [
        # Not in the register or the guide: an ID of our own, and no story.
        {
            "street": "גשר יהודית",
            "id": FIRST_OWN_ID,
            "register_name": None,
            "id_matched_by": "own",
            "guide_entry": None,
            "guide_entry_matched_by": "none",
            "name_en": None,
            "name_en_from": "none",
            "checked": False,
        },
        DIZENGOFF,
        # Similar names: the code and the entry it proposes need checking.
        {
            "street": "רוטשילד",
            "id": 1103,
            "register_name": "שדרות רוטשילד",
            "id_matched_by": "similar name",
            "guide_entry": "רוטשילד, בנימין אדמונד דה, הברון",
            "guide_entry_matched_by": "similar name",
            "name_en": "Rothschild Boulevard",
            "name_en_from": "OpenStreetMap",
            "checked": False,
        },
    ]


def test_writes_one_row_per_line_sorted_by_street(tmp_path: Path) -> None:
    path = tmp_path / "street-index.json"
    bezalel = {
        **DIZENGOFF,
        "street": "בצלאל",
        "id": 1020,
        "register_name": "בצלאל",
        "guide_entry": None,
        "name_en": "Bezalel",
    }

    write_rows(path, [DIZENGOFF, bezalel])

    assert path.read_text() == (
        '{\n  "streets": [\n'
        '    {"street": "בצלאל", "id": 1020, "register_name": "בצלאל", '
        '"id_matched_by": "same name", "guide_entry": null, "guide_entry_matched_by": "by hand", '
        '"name_en": "Bezalel", "name_en_from": "by hand", "checked": true},\n'
        '    {"street": "דיזנגוף", "id": 404, "register_name": "דיזנגוף", '
        '"id_matched_by": "same name", "guide_entry": "דיזנגוף", '
        '"guide_entry_matched_by": "by hand", "name_en": "Dizengoff", "name_en_from": "by hand", '
        '"checked": true}\n'
        "  ]\n}\n"
    )
    assert read_rows(path) == [bezalel, DIZENGOFF]
