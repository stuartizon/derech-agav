"""Checks on the committed streets file, which is edited by hand."""

import json
from collections import Counter
from pathlib import Path

from derech_agav_pipeline.street_ids.assign import FIRST_OWN_ID

PIPELINE = Path(__file__).parents[1]


def rows() -> list[dict]:
    return json.loads((PIPELINE / "processed/streets.json").read_text())["streets"]


def test_no_row_is_left_to_check() -> None:
    to_check = [
        row["street"]
        for row in rows()
        if "to check" in (row["id_matched_by"], row["guide_entry_matched_by"])
    ]

    assert to_check == [], (
        "Check these streets' rows in pipeline/processed/streets.json: fix the ID or the "
        "guide entry if they're wrong, and set id_matched_by and guide_entry_matched_by "
        'to "checked"'
    )


def test_has_one_row_per_street_and_says_how_each_part_matched() -> None:
    streets = rows()

    assert len({row["street"] for row in streets}) == len(streets)
    assert {row["id_matched_by"] for row in streets} <= {
        "same name",
        "similar name",
        "checked",
        "own",
    }
    assert {row["guide_entry_matched_by"] for row in streets} <= {
        "same name",
        "similar name",
        "checked",
        "none",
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
