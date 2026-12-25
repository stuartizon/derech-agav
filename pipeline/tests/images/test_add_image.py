"""Tests for adding a photo as a story's picture, with its credit."""

import io
import json
from pathlib import Path

import pytest
from PIL import Image

from derech_agav_pipeline.images.add import ImageError, add_image, usable

STORIES = [{"id": 1, "name": "Av"}, {"id": 70, "name": "Alexander Jannaeus"}, {"id": 240}]
CREDIT = {
    "source": "https://commons.wikimedia.org/wiki/File:Coin.jpg",
    "author": "Classical Numismatic Group",
    "licence": "CC BY-SA 4.0",
}
PORTRAIT = {"author": "Artist's impression", "licence": "made with Gemini"}
AV = {"source": "https://example.org/av", "author": "Hayez", "licence": "Public domain"}


def photo() -> bytes:
    """Red on its left half, blue on its right."""
    halves = Image.new("RGB", (800, 400), "red")
    halves.paste("blue", (400, 0, 800, 400))
    out = io.BytesIO()
    halves.save(out, "PNG")
    return out.getvalue()


@pytest.fixture
def images(tmp_path: Path) -> Path:
    path = tmp_path / "images.json"
    path.write_text(json.dumps({"images": {"1": AV, "240": AV}}))
    return path


def test_saves_the_photo_cropped_square_under_the_storys_number(images: Path) -> None:
    add_image("70", photo(), CREDIT, STORIES, images, images.parent / "images")

    with Image.open(images.parent / "images/70.webp") as picture:
        assert (picture.format, picture.size) == ("WEBP", (768, 768))


def test_crops_only_the_part_chosen(images: Path) -> None:
    add_image("70", photo(), CREDIT, STORIES, images, images.parent / "images", (0.5, 0, 0.5, 1))

    with Image.open(images.parent / "images/70.webp") as picture:
        pixel = picture.convert("RGB").getpixel((10, 10))
    assert isinstance(pixel, tuple)
    assert pixel[2] > 200 and pixel[0] < 50


def test_lists_its_credit_in_order_of_story_and_keeps_the_others(images: Path) -> None:
    add_image("70", photo(), CREDIT, STORIES, images, images.parent / "images")

    listed = json.loads(images.read_text())["images"]
    assert list(listed.items()) == [("1", AV), ("70", CREDIT), ("240", AV)]


def test_replaces_the_picture_a_story_had(images: Path) -> None:
    add_image("1", photo(), CREDIT, STORIES, images, images.parent / "images")

    assert json.loads(images.read_text())["images"] == {"1": CREDIT, "240": AV}


def test_refuses_a_story_there_is_not_or_a_licence_that_cannot_be_met(images: Path) -> None:
    before = images.read_text()

    with pytest.raises(ImageError, match="999"):
        add_image("999", photo(), CREDIT, STORIES, images, images.parent / "images")
    with pytest.raises(ImageError, match="GFDL"):
        add_image(
            "70", photo(), {**CREDIT, "licence": "GFDL"}, STORIES, images, images.parent / "images"
        )

    assert images.read_text() == before
    assert not (images.parent / "images").exists()


def test_a_portrait_made_with_gemini_has_no_source(images: Path) -> None:
    add_image("70", photo(), PORTRAIT, STORIES, images, images.parent / "images")

    assert json.loads(images.read_text())["images"]["70"] == PORTRAIT


def test_lists_the_caption_with_the_credit(images: Path) -> None:
    add_image(
        "70",
        photo(),
        PORTRAIT,
        STORIES,
        images,
        images.parent / "images",
        caption="Pelted with etrogs",
    )

    listed = json.loads(images.read_text())["images"]["70"]
    assert listed == {**PORTRAIT, "caption": "Pelted with etrogs"}


def test_refuses_a_caption_too_long_for_its_line(images: Path) -> None:
    with pytest.raises(ImageError, match="51"):
        add_image(
            "70",
            photo(),
            PORTRAIT,
            STORIES,
            images,
            images.parent / "images",
            caption="x" * 51,
        )


def test_refuses_a_photo_with_no_source(images: Path) -> None:
    credit = {"author": "Hayez", "licence": "Public domain"}

    with pytest.raises(ImageError, match="source"):
        add_image("70", photo(), credit, STORIES, images, images.parent / "images")


def test_refuses_a_part_outside_the_photo(images: Path) -> None:
    with pytest.raises(ImageError, match="part"):
        add_image(
            "70", photo(), CREDIT, STORIES, images, images.parent / "images", (0.6, 0, 0.5, 1)
        )


def test_licences_that_let_the_app_show_a_cropped_picture_with_a_credit() -> None:
    for licence in ("Public domain", "CC0", "CC BY 2.5", "CC BY-SA 3.0 de", "No restrictions"):
        assert usable(licence)
    for licence in ("CC BY-NC 4.0", "CC BY-ND 2.0", "GFDL", "", None):
        assert not usable(licence)


def test_a_picture_made_with_gemini_can_be_shown_since_its_credit_says_so() -> None:
    assert usable("made with Gemini")
