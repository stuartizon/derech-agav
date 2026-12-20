"""Tests for building the stories' images from the images file, and the page for checking them."""

import io
from pathlib import Path

import pytest
from PIL import Image

from derech_agav_pipeline.images import build
from derech_agav_pipeline.images.build import ImageError, build_images, image_name
from derech_agav_pipeline.images.crop import square_picture
from derech_agav_pipeline.images.review import review_page


def commons_file(name: str, licence: str = "Public domain", author: str = "Avraham Soskin") -> dict:
    return {
        "url": f"https://upload.wikimedia.org/{name}",
        "page": f"https://commons.wikimedia.org/wiki/File:{name}",
        "licence": licence,
        "licence_url": None,
        "author": author,
    }


class FakeCommons:
    """Commons, answering from a dictionary of files, and noting what was asked for."""

    def __init__(self, files: dict[str, dict]) -> None:
        self.commons = files
        self.asked: list[list[str]] = []
        self.downloaded: list[str] = []

    def files(self, names: list[str]) -> dict[str, dict]:
        self.asked.append(names)
        return {name: self.commons[name] for name in names if name in self.commons}

    def download(self, url: str) -> bytes:
        self.downloaded.append(url)
        out = io.BytesIO()
        Image.linear_gradient("L").rotate(90).resize((300, 400)).save(out, "JPEG")
        return out.getvalue()


COMMONS = {
    "Bialik.jpg": commons_file("Bialik.jpg"),
    "Coin.jpg": commons_file("Coin.jpg", "CC BY-SA 4.0", "Classical Numismatic Group"),
    "Alfasi.jpg": commons_file("Alfasi.jpg", "GFDL"),
}
BIALIK = {"name": "Hayim Nahman Bialik", "file": "Bialik.jpg"}
COIN = {"name": "Alexander Jannaeus", "file": "Coin.jpg", "part": [0.5, 0, 0.5, 1]}
IMAGES = {"240": BIALIK, "70": COIN}


def test_names_an_image_by_what_it_is_made_from() -> None:
    assert image_name(BIALIK) == image_name({"name": "Bialik", "file": "Bialik.jpg"})
    assert image_name(BIALIK) != image_name({**BIALIK, "part": [0, 0, 0.5, 1]})
    assert image_name(BIALIK) != image_name({**BIALIK, "file": "Bialik_1920.jpg"})
    assert image_name(BIALIK) == image_name({**BIALIK, "file": "Bialik.jpg".replace("_", " ")})
    assert len(image_name(BIALIK)) == 64


def test_names_an_image_again_when_the_crop_changes(monkeypatch: pytest.MonkeyPatch) -> None:
    before = image_name(BIALIK)
    monkeypatch.setattr(build, "CROP_VERSION", build.CROP_VERSION + 1)

    assert image_name(BIALIK) != before


def test_crops_each_image_named_by_what_it_is_made_from_and_credits_it(tmp_path: Path) -> None:
    built, _ = build_images(IMAGES, set(), FakeCommons(COMMONS), tmp_path)

    bialik = built["240"]
    # The app downloads it from app/images/<key>.webp.
    assert bialik["key"] == image_name(BIALIK)
    webp = (tmp_path / f"{image_name(BIALIK)}.webp").read_bytes()
    # The credit the app shows, and the Commons page, for the page for checking the images.
    assert bialik["credit"] == {"author": "Avraham Soskin", "licence": "Public domain"}
    assert bialik["page"] == "https://commons.wikimedia.org/wiki/File:Bialik.jpg"
    with Image.open(io.BytesIO(webp)) as image:
        assert (image.format, image.size) == ("WEBP", (768, 768))


def test_lists_the_names_of_the_new_images(tmp_path: Path) -> None:
    _, new = build_images(IMAGES, set(), FakeCommons(COMMONS), tmp_path)

    assert new == [image_name(BIALIK), image_name(COIN)]


def test_crops_only_the_images_not_built_before_but_credits_every_one(tmp_path: Path) -> None:
    commons = FakeCommons(COMMONS)

    built, new = build_images(IMAGES, {image_name(BIALIK)}, commons, tmp_path)

    assert commons.downloaded == ["https://upload.wikimedia.org/Coin.jpg"]
    assert not (tmp_path / f"{image_name(BIALIK)}.webp").exists()
    assert built["240"]["key"] == image_name(BIALIK)
    assert built["240"]["credit"]["author"] == "Avraham Soskin"
    assert new == [image_name(COIN)]
    assert commons.asked == [["Bialik.jpg", "Coin.jpg"]]


def test_crops_an_image_two_stories_share_once(tmp_path: Path) -> None:
    commons = FakeCommons(COMMONS)

    built, new = build_images(
        {"a": BIALIK, "b": {**BIALIK, "name": "Bialik House"}}, set(), commons, tmp_path
    )

    assert len(commons.downloaded) == 1
    assert new == [image_name(BIALIK)]
    assert built["a"]["key"] == built["b"]["key"]


def test_looks_for_a_face_only_in_an_image_with_no_part(
    tmp_path: Path, monkeypatch: pytest.MonkeyPatch
) -> None:
    looked: dict[bool, object] = {}

    def crop(data: bytes, faces: bool, part: object = None) -> bytes:
        looked[faces] = part
        return square_picture(data, faces, part)  # type: ignore[arg-type]

    monkeypatch.setattr(build, "square_picture", crop)

    build_images(IMAGES, set(), FakeCommons(COMMONS), tmp_path)

    assert looked == {True: None, False: (0.5, 0, 0.5, 1)}


def test_fails_when_a_file_is_not_on_commons(tmp_path: Path) -> None:
    with pytest.raises(ImageError, match="Elsewhere.jpg"):
        build_images(
            {"x": {"name": "X", "file": "Elsewhere.jpg"}}, set(), FakeCommons(COMMONS), tmp_path
        )


def test_fails_when_a_files_licence_cannot_be_met(tmp_path: Path) -> None:
    with pytest.raises(ImageError, match="Alfasi.jpg"):
        build_images(
            {"x": {"name": "X", "file": "Alfasi.jpg"}}, set(), FakeCommons(COMMONS), tmp_path
        )


def test_review_page_shows_each_image_with_its_credit(tmp_path: Path) -> None:
    built, _ = build_images(IMAGES, set(), FakeCommons(COMMONS), tmp_path)
    stories = [
        {"id": 240, "he_name": "ביאליק, חיים נחמן", "name": "Hayim Nahman Bialik"},
        {"id": 1, "he_name": "אב", "name": "Av"},
    ]

    page = review_page(stories, built)

    assert "Hayim Nahman Bialik" in page
    # The page is on R2 too, in review/, beside app/.
    assert f'src="../app/images/{image_name(BIALIK)}.webp"' in page
    assert "Avraham Soskin" in page
    assert 'href="https://commons.wikimedia.org/wiki/File:Bialik.jpg"' in page
    assert ">Av<" not in page
    assert "1 of 2 stories have an image" in page
