"""Tests for matching the street guide's entries to the street shapes by Hebrew name."""

from itertools import count

from derech_agav_pipeline.street_index.guide_entries import match_streets

_ids = count(1)


def entry(name: str, text: str = "Text.", see: str | None = None, **fields: object) -> dict:
    return {"id": next(_ids), "name": name, "other_names": [], "see": see, "text": text, **fields}


ROTHSCHILD = entry("רוטשילד, בנימין אדמונד דה, הברון")
REINES = entry("ריינס, יצחק יעקב")
GRUNEMANN = entry("גרונמן, שמואל")
NORDAU = entry('נורדאו, מקס, ד"ר')
YIGAL_ALLON = entry("יגאל אלון")
YIGAL_MOSSINSOHN = entry("מוסינזון, יגאל")


def matched(streets: list[str], entries: list[dict]) -> dict:
    """What each street matched: its story's heading and how, by street."""
    headings = {entry["id"]: entry["name"] for entry in entries}
    rows = match_streets(streets, entries)
    return {row["street"]: (headings.get(row["story"]), row["match"]) for row in rows}


def test_gives_the_id_of_the_entry_a_street_matches() -> None:
    reines = entry("ריינס, יצחק יעקב")

    [row] = match_streets(["יצחק יעקב ריינס"], [reines])

    assert row == {"street": "יצחק יעקב ריינס", "story": reines["id"], "match": "same name"}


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


def test_keeps_titles_when_a_name_is_only_a_title() -> None:
    # "אלוף" is a rank, and also the name of a street and an entry about it.
    assert matched(["אלוף"], [entry("אלוף")]) == {"אלוף": ("אלוף", "same name")}
