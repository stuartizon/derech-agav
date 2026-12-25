"""Checks on the committed pictures and their credits, which can be edited by hand."""

import json
from pathlib import Path

from PIL import Image

from derech_agav_pipeline.images.add import usable
from derech_agav_pipeline.images.crop import SIZE

DATA = Path(__file__).parents[2] / "data"
# As many characters as fit on one line under the picture in the app.
CAPTION_LENGTH = 50


def images() -> dict[str, dict]:
    return json.loads((DATA / "lookup/images.json").read_text())["images"]


def pictures() -> list[Path]:
    return sorted((DATA / "images").iterdir())


def test_each_image_is_for_a_story() -> None:
    guide = json.loads((DATA / "processed/street-guide.en.json").read_text())
    stories = {str(story["id"]) for story in guide["entries"]}

    assert set(images()) - stories == set()


def test_each_image_has_only_a_source_an_author_a_licence_and_maybe_a_caption() -> None:
    wrong = [
        key
        for key, image in images().items()
        if image["licence"] != "made with Gemini"
        and (
            set(image) - {"caption"} != {"source", "author", "licence"}
            or not image["source"].startswith("https://")
            or not image["author"]
        )
    ]

    assert wrong == []


def test_each_portrait_made_with_gemini_has_only_its_credit_and_maybe_a_caption() -> None:
    credit = {"author": "Artist's impression", "licence": "made with Gemini"}
    wrong = [
        key
        for key, image in images().items()
        if image["licence"] == "made with Gemini"
        and {name: value for name, value in image.items() if name != "caption"} != credit
    ]

    assert wrong == []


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


def test_each_licence_lets_the_app_show_the_image() -> None:
    wrong = {key: i["licence"] for key, i in images().items() if not usable(i["licence"])}

    assert wrong == {}


def test_each_image_has_its_picture_and_each_picture_its_credit() -> None:
    assert {path.name for path in pictures()} == {f"{key}.webp" for key in images()}


def test_each_picture_is_a_square_webp_of_the_right_size() -> None:
    def shape(path: Path) -> tuple[str | None, tuple[int, int]]:
        with Image.open(path) as picture:
            return picture.format, picture.size

    wrong = [path.name for path in pictures() if shape(path) != ("WEBP", (SIZE, SIZE))]

    assert wrong == []
