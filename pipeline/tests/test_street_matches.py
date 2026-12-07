"""Tests for matching the street guide's entries to the street shapes by Hebrew name."""

import json
from pathlib import Path

from derech_agav_pipeline.street_matches.match import match_streets, write_matches


def entry(name: str, text: str = "Text.", see: str | None = None, **fields: object) -> dict:
    return {"name": name, "other_names": [], "see": see, "text": text, **fields}


ROTHSCHILD = entry("רוטשילד, בנימין אדמונד דה, הברון")
REINES = entry("ריינס, יצחק יעקב")
GRUNEMANN = entry("גרונמן, שמואל")
NORDAU = entry('נורדאו, מקס, ד"ר')
YIGAL_ALLON = entry("יגאל אלון")
YIGAL_MOSSINSOHN = entry("מוסינזון, יגאל")


def matched(streets: list[str], entries: list[dict], checked: list[dict] | None = None) -> dict:
    """What each street matched: its entry's name and how, by street."""
    rows = match_streets(streets, entries, checked or [])
    return {row["street"]: (row["entry"], row["match"]) for row in rows}


def test_matches_the_same_name_with_different_spelling_marks_and_punctuation() -> None:
    abudarham = entry("דוד בן יוסף אַבּוּדַרהם")

    assert matched(["דוד בן יוסף אבודרהם"], [abudarham]) == {
        "דוד בן יוסף אבודרהם": ("דוד בן יוסף אַבּוּדַרהם", "same name")
    }


def test_matches_a_person_named_surname_first_in_the_guide() -> None:
    assert matched(["יצחק יעקב ריינס"], [REINES]) == {
        "יצחק יעקב ריינס": ("ריינס, יצחק יעקב", "same name")
    }


def test_sets_aside_street_types_and_titles() -> None:
    assert matched(["שד' נורדאו מקס ד\"ר"], [NORDAU]) == {
        "שד' נורדאו מקס ד\"ר": ('נורדאו, מקס, ד"ר', "same name")
    }


def test_matches_an_entry_s_other_name() -> None:
    neeman = entry("אבא ושרה", other_names=["נאמן"])

    assert matched(["נאמן"], [neeman]) == {"נאמן": ("אבא ושרה", "similar name")}


def test_matches_a_street_named_with_part_of_an_entry_s_name() -> None:
    assert matched(["ריינס", "שדרות רוטשילד"], [REINES, ROTHSCHILD]) == {
        "ריינס": ("ריינס, יצחק יעקב", "similar name"),
        "שדרות רוטשילד": ("רוטשילד, בנימין אדמונד דה, הברון", "similar name"),
    }


def test_matches_spelling_with_or_without_vav_and_yod() -> None:
    assert matched(["שמואל גרונימן"], [GRUNEMANN]) == {
        "שמואל גרונימן": ("גרונמן, שמואל", "similar name")
    }


def test_leaves_a_street_that_more_than_one_entry_fits() -> None:
    assert matched(["יגאל"], [YIGAL_ALLON, YIGAL_MOSSINSOHN]) == {"יגאל": (None, "none")}


def test_leaves_a_street_that_no_entry_fits() -> None:
    assert matched(["1063", "גשר הקריה"], [REINES]) == {
        "1063": (None, "none"),
        "גשר הקריה": (None, "none"),
    }


def test_matches_a_pointer_s_name_to_the_entry_it_points_to() -> None:
    pointer = entry('א"ד גורדון', text="", see="גורדון, אהרן דוד")
    gordon = entry("גורדון, אהרן דוד")

    assert matched(['א"ד גורדון'], [pointer, gordon]) == {
        'א"ד גורדון': ("גורדון, אהרן דוד", "same name")
    }


def test_never_matches_entries_that_share_a_name() -> None:
    # The guide has two entries called "יעקב", for Yaakov Zerubavel and Yaakov Steinberg.
    zerubavel = entry("יעקב", "על שמו של יעקב זרובבל.")
    steinberg = entry("יעקב", "על שם יעקב שטיינברג.")

    assert matched(["יעקב זרובבל"], [zerubavel, steinberg]) == {"יעקב זרובבל": (None, "none")}


def test_keeps_checked_rows_as_they_are() -> None:
    checked = [
        {"street": "יגאל", "entry": "יגאל אלון", "match": "checked"},
        {"street": "גשר הקריה", "entry": None, "match": "checked"},
    ]

    assert matched(["יגאל", "גשר הקריה"], [YIGAL_ALLON, YIGAL_MOSSINSOHN], checked) == {
        "יגאל": ("יגאל אלון", "checked"),
        "גשר הקריה": (None, "checked"),
    }


def test_drops_checked_rows_for_streets_that_are_gone() -> None:
    checked = [{"street": "רחוב שהיה", "entry": None, "match": "checked"}]

    assert matched(["ריינס"], [REINES], checked) == {"ריינס": ("ריינס, יצחק יעקב", "similar name")}


def test_updates_the_streets_file_and_keeps_the_checked_ones(tmp_path: Path) -> None:
    shapes = tmp_path / "streets.geojson"
    shapes.write_text(
        json.dumps(
            {
                "type": "FeatureCollection",
                "features": [
                    {"type": "Feature", "properties": {"name": n}, "geometry": None}
                    for n in ["יגאל", "ריינס"]
                ],
            }
        )
    )
    guide = tmp_path / "street-guide.json"
    guide.write_text(json.dumps({"entries": [REINES, YIGAL_ALLON, YIGAL_MOSSINSOHN]}))
    out = tmp_path / "streets.json"
    ids = {"register_name": None, "id_matched_by": "own"}
    out.write_text(
        json.dumps(
            {
                "streets": [
                    {
                        "street": "יגאל",
                        "id": 100000,
                        **ids,
                        "guide_entry": "יגאל אלון",
                        "guide_entry_matched_by": "checked",
                    },
                    {
                        "street": "ריינס",
                        "id": 100001,
                        **ids,
                        "guide_entry": None,
                        "guide_entry_matched_by": "none",
                    },
                ]
            }
        )
    )

    write_matches(shapes, guide, out)

    assert json.loads(out.read_text())["streets"] == [
        {
            "street": "יגאל",
            "id": 100000,
            **ids,
            "guide_entry": "יגאל אלון",
            "guide_entry_matched_by": "checked",
        },
        {
            "street": "ריינס",
            "id": 100001,
            **ids,
            "guide_entry": "ריינס, יצחק יעקב",
            "guide_entry_matched_by": "similar name",
        },
    ]


def test_keeps_titles_when_a_name_is_only_a_title() -> None:
    # "אלוף" is a rank, and also the name of a street and an entry about it.
    assert matched(["אלוף"], [entry("אלוף")]) == {"אלוף": ("אלוף", "same name")}
