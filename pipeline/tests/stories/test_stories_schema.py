"""Checks that the stories file is one that apps already out there can read.

`stories.schema.json` is a JSON Schema of what they can read. Phones keep the app version they have
for a while, so a change to it has to be made on purpose.
"""

import json
from pathlib import Path

from jsonschema import Draft202012Validator

from derech_agav_pipeline.stories import build, manifest

PIPELINE = Path(__file__).parents[2]
SCHEMA = Path(__file__).parent / "stories.schema.json"

HOW_TO_CHANGE_IT = f"""\
The stories file doesn't match {SCHEMA.name}.
- If the change could break an app that reads today's files (a field renamed, removed, sometimes
  missing, or with another type or meaning), it needs a new format. Raise FORMAT in build.py and
  manifest.py, and keep publishing the old manifest while older apps are around.
- If it only adds a field, the format stays. An app that starts to need the field still has to cope
  with stories files from before.
Then update {SCHEMA.name} to match. See "Publishing the stories and the map" in the README."""


def test_the_stories_file_matches_its_schema(tmp_path: Path) -> None:
    stories = build.write_stories(
        PIPELINE / "data/processed/street-guide.en.json",
        PIPELINE / "data/raw/street-guide.json",
        PIPELINE / "data/processed/recordings.json",
        PIPELINE / "data/lookup/images.json",
        PIPELINE / "data/lookup/street-index.json",
        PIPELINE / "data/lookup/sort-names.json",
        PIPELINE / "data/lookup/story-groups.json",
        tmp_path / "stories.json",
    )
    schema = json.loads(SCHEMA.read_text())
    Draft202012Validator.check_schema(schema)

    # A change usually breaks every story in the same way, so a few errors are enough.
    errors = [
        f"{error.json_path}: {error.message[:200]}"
        for error in Draft202012Validator(schema).iter_errors(stories)
    ][:5]

    assert not errors, "\n".join([HOW_TO_CHANGE_IT, *errors])


def test_the_manifest_has_the_same_format_as_the_stories_file() -> None:
    assert manifest.FORMAT == build.FORMAT
