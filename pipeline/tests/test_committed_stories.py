"""Checks that the committed stories file is built from the committed files it comes from."""

import json
from pathlib import Path

from derech_agav_pipeline.stories.build import build_stories

PROCESSED = Path(__file__).parents[1] / "processed"


def read(name: str) -> dict:
    return json.loads((PROCESSED / name).read_text())


def test_the_stories_file_is_up_to_date() -> None:
    built = build_stories(
        read("street-guide.en.json"), read("recordings.json"), read("street-index.json")["streets"]
    )

    assert read("stories.json") == built, (
        "pipeline/processed/stories.json is out of date: run ./go build-stories and commit it"
    )
