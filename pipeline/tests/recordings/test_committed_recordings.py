"""Checks on the committed list of recordings."""

import json
from pathlib import Path

PIPELINE = Path(__file__).parents[2]


def test_each_recording_is_of_a_translated_story_by_its_id() -> None:
    english = json.loads((PIPELINE / "data/processed/street-guide.en.json").read_text())["entries"]
    recordings = json.loads((PIPELINE / "data/processed/recordings.json").read_text())
    ids = {str(entry["id"]) for entry in english}

    wrong = [key for key in recordings["recordings"] if key not in ids]

    assert wrong == []
