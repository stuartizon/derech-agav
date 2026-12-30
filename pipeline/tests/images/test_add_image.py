"""Tests for adding a story's image."""

import hashlib
import io
import json
from pathlib import Path

import pytest
from PIL import Image

from derech_agav_pipeline.images.add import ImageError, add_image

STORIES = [{"id": 1, "name": "Av"}, {"id": 70, "name": "Alexander Jannaeus"}, {"id": 240}]
AV = {"sha256": "a1", "small_sha256": "b1"}


def painting() -> bytes:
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


def hashes(images: Path, story: str) -> dict[str, str]:
    """The hashes the story's image is listed with."""
    listed = json.loads(images.read_text())["images"][story]
    return {name: listed[name] for name in ("sha256", "small_sha256")}


def no_upload(name: str, image: bytes) -> None:
    pass


def noisy_painting() -> bytes:
    """One with enough detail that how it's compressed shows in its size."""
    out = io.BytesIO()
    Image.effect_noise((800, 800), 60).convert("RGB").save(out, "PNG")
    return out.getvalue()


def test_uploads_the_original_and_a_smaller_one_for_the_app_each_under_its_hash(
    images: Path,
) -> None:
    uploaded: dict[str, bytes] = {}

    path = add_image(
        "70",
        noisy_painting(),
        STORIES,
        images,
        images.parent / "out",
        upload=uploaded.__setitem__,
    )

    assert all(name == f"{hashlib.sha256(b).hexdigest()}.webp" for name, b in uploaded.items())
    listed = json.loads(images.read_text())["images"]["70"]
    original = uploaded[f"{listed['sha256']}.webp"]
    small = uploaded[f"{listed['small_sha256']}.webp"]
    assert len(uploaded) == 2
    assert len(small) < len(original)
    # The copy to look at is the one the app shows.
    assert path.read_bytes() == small


def test_does_not_list_an_image_it_could_not_upload(images: Path) -> None:
    before = images.read_text()

    def fail(name: str, image: bytes) -> None:
        raise OSError("R2 is down")

    with pytest.raises(OSError, match="R2 is down"):
        add_image("70", painting(), STORIES, images, images.parent / "out", upload=fail)

    assert images.read_text() == before


def test_saves_the_image_cropped_square_under_the_storys_number(images: Path) -> None:
    add_image("70", painting(), STORIES, images, images.parent / "out", upload=no_upload)

    with Image.open(images.parent / "out/70.webp") as image:
        assert (image.format, image.size) == ("WEBP", (768, 768))


def test_crops_only_the_part_chosen(images: Path) -> None:
    add_image(
        "70",
        painting(),
        STORIES,
        images,
        images.parent / "out",
        (0.5, 0, 0.5, 1),
        upload=no_upload,
    )

    with Image.open(images.parent / "out/70.webp") as image:
        pixel = image.convert("RGB").getpixel((10, 10))
    assert isinstance(pixel, tuple)
    assert pixel[2] > 200 and pixel[0] < 50


def test_lists_its_hashes_in_order_of_story_and_keeps_the_others(images: Path) -> None:
    add_image("70", painting(), STORIES, images, images.parent / "out", upload=no_upload)

    listed = json.loads(images.read_text())["images"]
    # The hashes are the names on R2, where the image goes instead of into the repo.
    added = hashes(images, "70")
    assert list(listed.items()) == [("1", AV), ("70", added), ("240", AV)]


def test_replaces_the_image_a_story_had(images: Path) -> None:
    add_image("1", painting(), STORIES, images, images.parent / "out", upload=no_upload)

    listed = json.loads(images.read_text())["images"]
    assert listed == {"1": hashes(images, "1"), "240": AV}


def test_refuses_a_story_there_is_not(images: Path) -> None:
    before = images.read_text()

    with pytest.raises(ImageError, match="999"):
        add_image("999", painting(), STORIES, images, images.parent / "out", upload=no_upload)

    assert images.read_text() == before
    assert not (images.parent / "out").exists()


def test_lists_its_caption(images: Path) -> None:
    add_image(
        "70",
        painting(),
        STORIES,
        images,
        images.parent / "out",
        caption="Pelted with etrogs",
        upload=no_upload,
    )

    listed = json.loads(images.read_text())["images"]["70"]
    assert listed == {**hashes(images, "70"), "caption": "Pelted with etrogs"}


def test_an_image_needs_no_caption(images: Path) -> None:
    add_image("70", painting(), STORIES, images, images.parent / "out", upload=no_upload)

    listed = json.loads(images.read_text())["images"]["70"]
    assert listed == hashes(images, "70")


def test_refuses_a_part_outside_the_image(images: Path) -> None:
    with pytest.raises(ImageError, match="part"):
        add_image(
            "70",
            painting(),
            STORIES,
            images,
            images.parent / "out",
            (0.6, 0, 0.5, 1),
            upload=no_upload,
        )
