"""Checks that the stories file keeps the shape that apps already out there can read.

`stories-shape.json` is that shape: each field with the type of its value, and a `?` after the name
of a field that some stories don't have. Phones keep the app version they have for a while, so a
change to the shape has to be made on purpose.
"""

import json
from pathlib import Path

from derech_agav_pipeline.stories import build, manifest

PIPELINE = Path(__file__).parents[2]
SHAPE = Path(__file__).parent / "stories-shape.json"

HOW_TO_CHANGE_IT = f"""\
The stories file's shape isn't the one in {SHAPE.name}.
- If the change could break an app that reads today's shape (a field renamed, removed, sometimes
  missing, or with another type or meaning), it needs a new format. Raise FORMAT in build.py and
  manifest.py, and keep publishing the old manifest while older apps are around.
- If it only adds a field, or every story now has one that some didn't (its ? goes), the format
  stays. An app that starts to need the field still has to cope with stories files from before.
Then update {SHAPE.name} to match. See "Publishing the stories and the map" in the README."""


def shape(values: list) -> object:
    """The shape these values share: a dict's fields, a list's items, or else the type's name."""
    if all(isinstance(value, dict) for value in values):
        fields = dict.fromkeys(field for value in values for field in value)
        return {
            field if all(field in value for value in values) else f"{field}?": shape(
                [value[field] for value in values if field in value]
            )
            for field in fields
        }
    if all(isinstance(value, list) for value in values):
        return [shape([item for value in values for item in value])]
    # JSON has one type for numbers, so 47 and 47.5 have the same shape.
    names = {"number" if type(v) in (int, float) else type(v).__name__ for v in values}
    return " or ".join(sorted(names))


def test_a_field_only_some_have_is_marked() -> None:
    stories = [{"id": 1, "image": {"key": "a"}}, {"id": 2.5, "streets": [3]}]

    assert shape(stories) == {
        "id": "number",
        "image?": {"key": "str"},
        "streets?": ["number"],
    }


def test_the_stories_file_has_the_shape_apps_can_read(tmp_path: Path) -> None:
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

    # The format itself, not only its type, so the shape can't change without a look at both.
    actual = shape([stories]) | {"format": stories["format"]}  # type: ignore[operator]
    assert actual == json.loads(SHAPE.read_text()), HOW_TO_CHANGE_IT


def test_the_manifest_has_the_same_format_as_the_stories_file() -> None:
    assert manifest.FORMAT == build.FORMAT
