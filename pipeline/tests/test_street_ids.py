"""Tests for giving each street a permanent ID from the national street register."""

import json
import urllib.parse
from pathlib import Path

from shapely.geometry import LineString, MultiLineString

from derech_agav_pipeline.street_ids.assign import FIRST_OWN_ID, assign_ids
from derech_agav_pipeline.street_ids.fetch import fetch_register


def register_row(code: int, name: str, official_code: int | None = None) -> dict:
    """A row of the register: a code and a name, which is another name for `official_code`."""
    return {"code": code, "official_code": official_code or code, "name": name}


REGISTER = [
    register_row(404, "דיזנגוף"),
    register_row(10001, "דיזינגוף", official_code=404),
    register_row(456, "ז'בוטינסקי"),
    register_row(1020, "בצלאל"),
    register_row(1103, "שדרות רוטשילד"),
    register_row(1216, "סמ הכרמל"),
    register_row(1224, "הכרמל"),
    register_row(1566, "גילוץ דבורה ומנחם"),
    register_row(9600, "רח 1096", official_code=1566),
    register_row(198, 'עגנון ש"י'),
    register_row(628, "בילינסון"),
    register_row(2302, "גולומב"),
    register_row(1204, "הרב קוק"),
]


def line(x: float, length: float = 0.001) -> MultiLineString:
    """A short north-south street at longitude 34.77 + `x`, in degrees."""
    return MultiLineString([LineString([(34.77 + x, 32.08), (34.77 + x, 32.08 + length)])])


def assigned(
    streets: dict[str, MultiLineString], existing: list[dict] | None = None
) -> dict[str, tuple[int, str]]:
    """Each street's ID and how it was matched, by name."""
    rows = assign_ids(streets, REGISTER, existing or [])
    return {row["street"]: (row["id"], row["match"]) for row in rows}


def test_gives_a_street_with_an_official_name_its_code() -> None:
    rows = assign_ids({"דיזנגוף": line(0)}, REGISTER, [])

    assert rows == [{"street": "דיזנגוף", "id": 404, "register": "דיזנגוף", "match": "same name"}]


def test_gives_a_street_with_another_name_in_the_register_the_official_code() -> None:
    assert assigned({"דיזינגוף": line(0)}) == {"דיזינגוף": (404, "same name")}


def test_matches_names_spelled_or_ordered_differently() -> None:
    assert assigned(
        {
            "ש״י עגנון": line(0),
            "סמטת הכרמל": line(0.01),
            "ביילינסון": line(0.02),
            "רוטשילד": line(0.03),
            "קוק": line(0.04),
            "1096": line(0.05),
        }
    ) == {
        # Hebrew and ASCII quotes, and the other word order.
        "ש״י עגנון": (198, "similar name"),
        # The same street type, written out, and not הכרמל.
        "סמטת הכרמל": (1216, "similar name"),
        # Spelled with and without ו and י.
        "ביילינסון": (628, "similar name"),
        # Without its street type, when only one street of that name has a code.
        "רוטשילד": (1103, "similar name"),
        # Without a title.
        "קוק": (1204, "similar name"),
        # A numbered street, "רח 1096" in the register, which has since been named.
        "1096": (1566, "similar name"),
    }


def test_gives_streets_the_register_does_not_have_ids_of_their_own() -> None:
    assert assigned({"גשר יהודית": line(0), "אצטדיון בלומפילד": line(0.01)}) == {
        "אצטדיון בלומפילד": (FIRST_OWN_ID, "own"),
        "גשר יהודית": (FIRST_OWN_ID + 1, "own"),
    }


def test_streets_with_one_code_that_touch_share_its_id() -> None:
    # Two names OpenStreetMap uses for pieces of one street, end to end.
    assert assigned({"ז'בוטינסקי": line(0), "שביל ז'בוטינסקי": line(0, length=-0.001)}) == {
        "ז'בוטינסקי": (456, "same name"),
        "שביל ז'בוטינסקי": (456, "similar name"),
    }


def test_streets_with_one_code_in_separate_places_get_separate_ids() -> None:
    # Bezalel Street and Kikar Bezalel are 1.5 km apart. The one whose name is in the
    # register keeps the code.
    assert assigned({"בצלאל": line(0), "כיכר בצלאל": line(0.015)}) == {
        "בצלאל": (1020, "same name"),
        "כיכר בצלאל": (FIRST_OWN_ID, "own"),
    }


def test_keeps_the_rows_already_in_the_register() -> None:
    existing = [
        # Checked by hand, and a street that's no longer in OpenStreetMap.
        {"street": "גולומוב", "id": 2302, "register": "גולומב", "match": "checked"},
        {"street": "רחוב שנעלם", "id": FIRST_OWN_ID + 3, "register": None, "match": "own"},
    ]

    rows = assign_ids({"גולומוב": line(0), "שנקר": line(0.01)}, REGISTER, existing)

    assert rows == [
        {"street": "גולומוב", "id": 2302, "register": "גולומב", "match": "checked"},
        {"street": "רחוב שנעלם", "id": FIRST_OWN_ID + 3, "register": None, "match": "own"},
        # New IDs of our own carry on after the highest one so far.
        {"street": "שנקר", "id": FIRST_OWN_ID + 4, "register": None, "match": "own"},
    ]


def test_a_new_street_in_another_place_does_not_take_an_existing_street_s_id() -> None:
    existing = [{"street": "בצלאל", "id": 1020, "register": "בצלאל", "match": "same name"}]

    assert assigned({"בצלאל": line(0), "כיכר בצלאל": line(0.015)}, existing) == {
        "בצלאל": (1020, "same name"),
        "כיכר בצלאל": (FIRST_OWN_ID, "own"),
    }


<<<<<<< HEAD
=======
def test_adds_rows_to_the_streets_file_keeping_their_stories(tmp_path: Path) -> None:
    shapes = tmp_path / "streets.geojson"
    features = [
        {"type": "Feature", "properties": {"name": name}, "geometry": geometry.__geo_interface__}
        for name, geometry in [("דיזנגוף", line(0)), ("בצלאל", line(0.01))]
    ]
    shapes.write_text(json.dumps({"type": "FeatureCollection", "features": features}))
    register = tmp_path / "street-register.json"
    register.write_text(json.dumps({"rows": REGISTER}))
    out = tmp_path / "streets.json"
    out.write_text(
        '{"streets": [{"street": "דיזנגוף", "id": 404, "register_name": "דיזנגוף", '
        '"id_matched_by": "same name", "guide_entry": "דיזנגוף, מאיר", '
        '"guide_entry_matched_by": "same name"}]}'
    )

    write_ids(shapes, register, out)

    # One row per line, sorted by street. A new street has no story until it's matched.
    assert out.read_text() == (
        '{\n  "streets": [\n'
        '    {"street": "בצלאל", "id": 1020, "register_name": "בצלאל", '
        '"id_matched_by": "same name", "guide_entry": null, "guide_entry_matched_by": "none"},\n'
        '    {"street": "דיזנגוף", "id": 404, "register_name": "דיזנגוף", '
        '"id_matched_by": "same name", "guide_entry": "דיזנגוף, מאיר", '
        '"guide_entry_matched_by": "same name"}\n'
        "  ]\n}\n"
    )


>>>>>>> origin/main
def test_fetches_tel_aviv_s_rows_of_the_register(tmp_path: Path) -> None:
    urls = []

    def get_json(url: str) -> dict:
        urls.append(url)
        return {
            "success": True,
            "result": {
                "total": 2,
                "records": [
                    {
                        "_id": 9,
                        "city_code": 5000,
                        "city_name": "תל אביב - יפו",
                        "street_code": "10001",
                        "street_name": " דיזינגוף ",
                        "street_name_status": "synonym of 404",
                        "official_code": 404,
                    },
                    {
                        "_id": 8,
                        "city_code": 5000,
                        "city_name": "תל אביב - יפו",
                        "street_code": "404",
                        "street_name": "דיזנגוף",
                        "street_name_status": "official",
                        "official_code": 404,
                    },
                ],
            },
        }

    out = tmp_path / "street-register.json"
    rows = fetch_register(out, get_json=get_json)

    assert "city_code" in urllib.parse.unquote(urls[0])
    # Sorted by code, so the file only changes when the register does.
    assert rows == [
        {"code": 404, "official_code": 404, "name": "דיזנגוף"},
        {"code": 10001, "official_code": 404, "name": "דיזינגוף"},
    ]
    assert json.loads(out.read_text())["rows"] == rows
