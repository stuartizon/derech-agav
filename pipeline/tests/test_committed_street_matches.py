"""Checks on the committed street matches, which are edited by hand."""

import json
from collections import Counter
from pathlib import Path

SOURCES = Path(__file__).parents[1] / "sources"


def test_every_matched_entry_is_one_entry_with_text_in_the_guide() -> None:
    guide = json.loads((SOURCES / "raw/street-guide.json").read_text())["entries"]
    told = Counter(entry["name"] for entry in guide if entry["text"])
    rows = json.loads((SOURCES / "processed/street-matches.json").read_text())["streets"]

    wrong = [row for row in rows if row["entry"] is not None and told[row["entry"]] != 1]

    assert wrong == []


def test_has_one_row_per_street_and_says_how_it_matched() -> None:
    rows = json.loads((SOURCES / "processed/street-matches.json").read_text())["streets"]

    assert len({row["street"] for row in rows}) == len(rows)
    assert {row["match"] for row in rows} <= {"same name", "similar name", "checked", "none"}
