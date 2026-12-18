"""Checks on the committed images file, which is edited by hand."""

import json
from pathlib import Path

PIPELINE = Path(__file__).parents[2]


def images() -> dict[str, dict]:
    return json.loads((PIPELINE / "data/processed/images.json").read_text())["images"]


def stories() -> list[dict]:
    return json.loads((PIPELINE / "data/processed/street-guide.en.json").read_text())["entries"]


def test_each_image_is_for_a_story_by_its_hebrew_and_english_names() -> None:
    names = {story["he_name"]: story["name"] for story in stories()}

    wrong = [key for key, image in images().items() if names.get(key) != image["name"]]

    assert wrong == []


def test_each_image_has_only_a_name_a_commons_file_and_maybe_a_part() -> None:
    wrong = [
        key
        for key, image in images().items()
        if set(image) - {"part"} != {"name", "file"} or not image["file"] or " " in image["file"]
    ]

    assert wrong == []


def test_each_part_is_inside_its_picture() -> None:
    def inside(part: list[float]) -> bool:
        left, top, width, height = part
        return (
            min(left, top) >= 0 and min(width, height) > 0 and max(left + width, top + height) <= 1
        )

    wrong = [
        key
        for key, image in images().items()
        if "part" in image and (len(image["part"]) != 4 or not inside(image["part"]))
    ]

    assert wrong == []
