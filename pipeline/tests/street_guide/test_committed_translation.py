"""Checks on the committed translation of the street guide."""

import json
from pathlib import Path

PIPELINE = Path(__file__).parents[2]


def test_each_translation_is_of_the_guide_entry_with_its_id() -> None:
    guide = json.loads((PIPELINE / "data/raw/street-guide.json").read_text())["entries"]
    english = json.loads((PIPELINE / "data/processed/street-guide.en.json").read_text())["entries"]
    headings = {entry["id"]: entry["name"] for entry in guide if entry["text"]}

    wrong = [entry for entry in english if headings.get(entry["id"]) != entry["he_name"]]

    assert wrong == []
    assert len({entry["id"] for entry in english}) == len(english)
