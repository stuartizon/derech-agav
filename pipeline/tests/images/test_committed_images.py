"""Checks on the committed list of images, which can be edited by hand."""

import json
import re
from pathlib import Path

DATA = Path(__file__).parents[2] / "data"
# As many characters as fit on one line under the image in the app.
CAPTION_LENGTH = 50


def images() -> dict[str, dict]:
    return json.loads((DATA / "lookup/images.json").read_text())["images"]


def test_each_image_is_for_a_story() -> None:
    guide = json.loads((DATA / "processed/street-guide.en.json").read_text())
    stories = {str(story["id"]) for story in guide["entries"]}

    assert set(images()) - stories == set()


def test_each_image_has_the_hashes_that_name_it_on_r2() -> None:
    wrong = [
        key
        for key, image in images().items()
        # One with no smaller file shows its original.
        if not re.fullmatch("[0-9a-f]{64}", image.get("sha256", ""))
        or not re.fullmatch("[0-9a-f]{64}", image.get("small_sha256", image["sha256"]))
    ]

    assert wrong == []


def test_each_image_lists_only_its_hashes_and_caption() -> None:
    wrong = {
        key: image
        for key, image in images().items()
        if set(image) - {"sha256", "small_sha256", "caption"}
    }

    assert wrong == {}


def test_each_caption_is_a_few_words_on_one_line() -> None:
    wrong = {
        key: image["caption"]
        for key, image in images().items()
        if "caption" in image
        and (
            not 0 < len(image["caption"]) <= CAPTION_LENGTH
            or image["caption"] != image["caption"].strip()
            or image["caption"].endswith(".")
            or any(mark in image["caption"] for mark in "\n—·")
        )
    }

    assert wrong == {}
