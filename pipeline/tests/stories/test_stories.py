"""Tests for building the stories file the app reads."""

import hashlib
import json
from pathlib import Path

from derech_agav_pipeline.stories.build import build_stories, picture_keys, write_stories


def english(id: int, he_name: str, name: str, text: str, **opening: str) -> dict:
    return {"id": id, "he_name": he_name, "name": name, "text": text, **opening}


def recording(sha256: str, seconds: float) -> dict:
    return {
        "sha256": sha256,
        "seconds": seconds,
        "recording_hash": "h",
        "recorded_at": "2026-12-14T10:00:00Z",
    }


def row(street: str, id: int, story: int | None) -> dict:
    return {"id": id, "name_osm": street, "story": story}


BIALIK = english(
    240,
    "ביאליק, חיים נחמן",
    "Hayim Nahman Bialik",
    "Poet and translator. Born in Ukraine.",
    opening="Bialik Street is named for Hayim Nahman Bialik, poet and translator.",
    replaces="Poet and translator.",
)
SHABAZI = english(1801, "שבזי, שלום", "Shalom Shabazi", "Poet of Yemenite Jewry.")
UNRECORDED = english(6, "אבוקה", "Avuka", "An agricultural farm.")
NO_STREET = english(410, "הבימה", "Habima", "A theater.")

GUIDE = {"model": "m", "entries": [SHABAZI, BIALIK, UNRECORDED, NO_STREET]}


def hebrew(id: int, name: str, born: str | None = None, died: str | None = None) -> dict:
    return {"id": id, "name": name, "born": born, "died": died, "text": "..."}


# The Hebrew guide says who is a person: an entry with dates or a surname before a comma.
HEBREW = {
    "entries": [
        hebrew(240, "ביאליק, חיים נחמן"),
        hebrew(1801, "שבזי שלום", born="1619", died="1720"),
        hebrew(6, "אבוקה"),
        hebrew(410, "הבימה"),
    ]
}
SORT_NAMES = {"sort_names": {"1801": {"name": "Shalom Shabazi", "sort_name": "Shabazi"}}}
RECORDINGS = {
    "recordings": {
        "240": recording("b1", 40.5),
        "1801": recording("s1", 30.25),
        "410": recording("h1", 20.0),
    }
}
IMAGES = {
    "images": {
        "240": {
            "source": "https://commons.wikimedia.org/wiki/File:Bialik.jpg",
            "author": "Avraham Soskin",
            "licence": "Public domain",
        },
    }
}
PICTURE_KEYS = {"240": "p1"}
ROWS = [
    row("ביאליק", 300, 240),
    row("שבזי", 900, 1801),
    # Touching streets share an ID, and a bridge on a street may have no entry of its own.
    row("גשר שבזי", 900, None),
    row("סמטת שבזי", 901, 1801),
    row("אבוקה", 100, 6),
    row("1063", 1063, None),
]


def test_gives_each_story_its_text_recording_picture_and_street_ids() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, PICTURE_KEYS, ROWS, SORT_NAMES)

    assert stories["format"] == 3
    bialik = next(s for s in stories["stories"] if s["id"] == 240)
    assert bialik == {
        "id": 240,
        "name": "Hayim Nahman Bialik",
        "sort_name": "Bialik, Hayim Nahman",
        "text": "Bialik Street is named for Hayim Nahman Bialik, poet and translator. "
        "Born in Ukraine.",
        # Only hashes: the app finds the files from the manifest's base address.
        "recording": {"sha256": "b1", "seconds": 40.5},
        # Only what the app shows, not where the picture came from.
        "picture": {
            "key": "p1",
            "credit": {"author": "Avraham Soskin", "licence": "Public domain"},
        },
        "streets": [300],
    }


def test_gives_a_picture_its_caption_where_it_has_one() -> None:
    captioned = {"images": {"240": {**IMAGES["images"]["240"], "caption": "At his desk"}}}

    stories = build_stories(GUIDE, HEBREW, RECORDINGS, captioned, PICTURE_KEYS, ROWS, SORT_NAMES)

    bialik = next(s for s in stories["stories"] if s["id"] == 240)
    assert bialik["picture"] == {
        "key": "p1",
        "caption": "At his desk",
        "credit": {"author": "Avraham Soskin", "licence": "Public domain"},
    }


def test_lists_each_street_id_once_in_order() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, PICTURE_KEYS, ROWS, SORT_NAMES)

    shabazi = next(s for s in stories["stories"] if s["id"] == 1801)
    assert shabazi["streets"] == [900, 901]
    assert shabazi["text"] == "Poet of Yemenite Jewry."
    # A story with no picture has none in the file, and the app shows its initials.
    assert "picture" not in shabazi


def test_sorts_a_story_by_its_hand_written_sort_name_where_it_has_one() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, PICTURE_KEYS, ROWS, SORT_NAMES)

    shabazi = next(s for s in stories["stories"] if s["id"] == 1801)
    assert shabazi["sort_name"] == "Shabazi"


def test_leaves_out_stories_with_no_recording_or_no_street() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, PICTURE_KEYS, ROWS, SORT_NAMES)

    # Sorted by ID, so the file only changes when the stories do.
    assert [s["id"] for s in stories["stories"]] == [240, 1801]


def test_writes_the_same_bytes_for_the_same_stories(tmp_path: Path) -> None:
    guide, recordings, index = tmp_path / "guide.json", tmp_path / "rec.json", tmp_path / "i.json"
    images, he, sort_names = tmp_path / "images.json", tmp_path / "he.json", tmp_path / "sort.json"
    guide.write_text(json.dumps(GUIDE))
    he.write_text(json.dumps(HEBREW))
    sort_names.write_text(json.dumps(SORT_NAMES))
    recordings.write_text(json.dumps(RECORDINGS))
    images.write_text(json.dumps(IMAGES))
    pictures = tmp_path / "images"
    pictures.mkdir()
    (pictures / "240.webp").write_bytes(b"Bialik")
    index.write_text(json.dumps({"streets": ROWS}))
    first, second = tmp_path / "1.json", tmp_path / "2.json"

    write_stories(guide, he, recordings, images, pictures, index, sort_names, first)
    write_stories(guide, he, recordings, images, pictures, index, sort_names, second)

    assert first.read_bytes() == second.read_bytes()
    assert json.loads(first.read_text()) == build_stories(
        GUIDE,
        HEBREW,
        RECORDINGS,
        IMAGES,
        picture_keys(IMAGES, pictures),
        ROWS,
        SORT_NAMES,
    )


def test_names_each_picture_by_its_bytes_so_a_new_picture_has_a_new_name(tmp_path: Path) -> None:
    (tmp_path / "240.webp").write_bytes(b"Bialik")
    before = picture_keys(IMAGES, tmp_path)
    (tmp_path / "240.webp").write_bytes(b"Bialik in 1920")

    # The name it's uploaded to R2 under.
    assert before == {"240": hashlib.sha256(b"Bialik").hexdigest()}
    assert picture_keys(IMAGES, tmp_path) != before
