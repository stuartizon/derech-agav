"""Checks on the committed ID register, which is edited by hand."""

import json
from pathlib import Path

from derech_agav_pipeline.street_ids.assign import FIRST_OWN_ID

SOURCES = Path(__file__).parents[1] / "sources"


def test_has_one_row_per_street_and_says_how_it_matched() -> None:
    rows = json.loads((SOURCES / "processed/street-ids.json").read_text())["streets"]

    assert len({row["street"] for row in rows}) == len(rows)
    assert {row["match"] for row in rows} <= {"same name", "similar name", "checked", "own"}


def test_every_id_is_a_code_in_the_street_register_or_one_of_our_own() -> None:
    register = json.loads((SOURCES / "raw/street-register.json").read_text())["rows"]
    official = {row["code"]: row["name"] for row in register if row["code"] == row["official_code"]}
    rows = json.loads((SOURCES / "processed/street-ids.json").read_text())["streets"]

    wrong = [
        row
        for row in rows
        if (row["id"] >= FIRST_OWN_ID and row["register"] is not None)
        or (row["id"] < FIRST_OWN_ID and official.get(row["id"]) != row["register"])
    ]

    assert wrong == []
