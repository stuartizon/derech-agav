"""Checks on the committed street index, which is edited by hand."""

import json
from collections import Counter
from pathlib import Path

from derech_agav_pipeline.street_ids.assign import FIRST_OWN_ID

PIPELINE = Path(__file__).parents[1]


def rows() -> list[dict]:
    return json.loads((PIPELINE / "processed/street-index.json").read_text())["streets"]


def test_every_row_is_checked() -> None:
    to_check = [row["street"] for row in rows() if not row["checked"]]

    assert to_check == [], (
        "Check these streets' rows in pipeline/processed/street-index.json, fix the ID or the "
        'guide entry if they\'re wrong (and say "by hand"), and set "checked" to true'
    )


def test_has_one_row_per_street_and_says_how_each_part_matched() -> None:
    streets = rows()

    assert len({row["street"] for row in streets}) == len(streets)
    assert {row["id_matched_by"] for row in streets} <= {
        "same name",
        "similar name",
        "own",
        "by hand",
    }
    assert {row["guide_entry_matched_by"] for row in streets} <= {
        "same name",
        "similar name",
        "none",
        "by hand",
    }


def test_every_id_is_a_code_in_the_street_register_or_one_of_our_own() -> None:
    register = json.loads((PIPELINE / "raw/street-register.json").read_text())["rows"]
    official = {row["code"]: row["name"] for row in register if row["code"] == row["official_code"]}

    wrong = [
        row
        for row in rows()
        if (row["id"] >= FIRST_OWN_ID and row["register_name"] is not None)
        or (row["id"] < FIRST_OWN_ID and official.get(row["id"]) != row["register_name"])
    ]

    assert wrong == []


def test_every_matched_entry_is_one_entry_with_text_in_the_guide() -> None:
    guide = json.loads((PIPELINE / "raw/street-guide.json").read_text())["entries"]
    told = Counter(entry["name"] for entry in guide if entry["text"])

    wrong = [
        row for row in rows() if row["guide_entry"] is not None and told[row["guide_entry"]] != 1
    ]

    assert wrong == []


def test_every_named_street_has_an_english_name() -> None:
    # A numbered street, like 1019, is the same number in English.
    missing = [
        row["street"] for row in rows() if row["name_en"] is None and not row["street"].isdigit()
    ]

    assert missing == [], (
        "Give these streets an English name in pipeline/processed/street-index.json, "
        '(and say "by hand")'
    )
    assert {row["name_en_from"] for row in rows()} <= {"OpenStreetMap", "by hand", "none"}


def test_english_names_follow_the_naming_rules() -> None:
    # The rules are in pipeline/README.md, under "English names".
    wrong = [
        row["name_en"]
        for row in rows()
        if row["name_en"]
        and (
            # Written in capitals, like the city's own list. Initials, like Y.L. Peretz, are fine.
            any(
                len(letters) > 3 and letters.isupper()
                for letters in (
                    "".join(filter(str.isalpha, word)) for word in row["name_en"].split()
                )
            )
            # The kind of street goes unsaid, as on the map's signs: Dizengoff, not Dizengoff
            # Street.
            or any(word in {"Street", "St.", "Rehov"} for word in row["name_en"].split())
            or row["name_en"] != row["name_en"].strip()
            or "  " in row["name_en"]
        )
    ]

    assert wrong == []
