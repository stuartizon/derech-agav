"""Tests for building the stories file the app reads."""

import json
from pathlib import Path

from derech_agav_pipeline.stories.build import build_stories, write_stories


def english(he_name: str, name: str, text: str, **opening: str) -> dict:
    return {"letter": he_name[0], "he_name": he_name, "name": name, "text": text, **opening}


def recording(sha256: str, seconds: float) -> dict:
    return {
        "sha256": sha256,
        "seconds": seconds,
        "recording_hash": "h",
        "recorded_at": "2026-12-14T10:00:00Z",
    }


URL = "https://files.example"


def row(street: str, id: int, guide_entry: str | None) -> dict:
    return {"street": street, "id": id, "guide_entry": guide_entry}


BIALIK = english(
    "ביאליק, חיים נחמן",
    "Hayim Nahman Bialik",
    "Poet and translator. Born in Ukraine.",
    opening="Bialik Street is named for Hayim Nahman Bialik, poet and translator.",
    replaces="Poet and translator.",
)
SHABAZI = english("שבזי, שלום", "Shalom Shabazi", "Poet of Yemenite Jewry.")
UNRECORDED = english("אבוקה", "Avuka", "An agricultural farm.")
NO_STREET = english("הבימה", "Habima", "A theater.")

GUIDE = {"model": "m", "entries": [SHABAZI, BIALIK, UNRECORDED, NO_STREET]}
RECORDINGS = {
    "recordings": {
        "ביאליק, חיים נחמן": recording("b1", 40.5),
        "שבזי, שלום": recording("s1", 30.25),
        "הבימה": recording("h1", 20.0),
    }
}
PICTURES = {
    "pictures": {
        "ביאליק, חיים נחמן": {
            "input_hash": "p",
            "wikidata": "Q359705",
            "picture": {
                "sha256": "p1",
                "credit": {
                    "author": "Avraham Soskin",
                    "licence": "Public domain",
                    "licence_url": None,
                    "source": "https://commons.wikimedia.org/wiki/File:Bialik.jpg",
                },
            },
        },
        "שבזי, שלום": {"input_hash": "q", "wikidata": None, "picture": None},
    }
}
ROWS = [
    row("ביאליק", 300, "ביאליק, חיים נחמן"),
    row("שבזי", 900, "שבזי, שלום"),
    # Touching streets share an ID, and a bridge on a street may have no entry of its own.
    row("גשר שבזי", 900, None),
    row("סמטת שבזי", 901, "שבזי, שלום"),
    row("אבוקה", 100, "אבוקה"),
    row("1063", 1063, None),
]


def test_gives_each_story_its_text_recording_picture_and_street_ids() -> None:
    stories = build_stories(GUIDE, RECORDINGS, PICTURES, ROWS, URL)

    assert stories["format"] == 1
    bialik = next(s for s in stories["stories"] if s["id"] == "ביאליק, חיים נחמן")
    assert bialik == {
        "id": "ביאליק, חיים נחמן",
        "name": "Hayim Nahman Bialik",
        "text": "Bialik Street is named for Hayim Nahman Bialik, poet and translator. "
        "Born in Ukraine.",
        "recording": {
            "url": "https://files.example/app/audio/b1.mp3",
            "sha256": "b1",
            "seconds": 40.5,
        },
        "picture": {
            "url": "https://files.example/app/pictures/p1.webp",
            **PICTURES["pictures"]["ביאליק, חיים נחמן"]["picture"],
        },
        "streets": [300],
    }


def test_lists_each_street_id_once_in_order() -> None:
    stories = build_stories(GUIDE, RECORDINGS, PICTURES, ROWS, URL)

    shabazi = next(s for s in stories["stories"] if s["id"] == "שבזי, שלום")
    assert shabazi["streets"] == [900, 901]
    assert shabazi["text"] == "Poet of Yemenite Jewry."
    # A story with no picture has none in the file, and the app shows its initials.
    assert "picture" not in shabazi


def test_leaves_out_stories_with_no_recording_or_no_street() -> None:
    stories = build_stories(GUIDE, RECORDINGS, PICTURES, ROWS, URL)

    # Sorted by entry, so the file only changes when the stories do.
    assert [s["id"] for s in stories["stories"]] == ["ביאליק, חיים נחמן", "שבזי, שלום"]


def test_writes_the_same_bytes_for_the_same_stories(tmp_path: Path) -> None:
    guide, recordings, index = tmp_path / "guide.json", tmp_path / "rec.json", tmp_path / "i.json"
    pictures = tmp_path / "pictures.json"
    guide.write_text(json.dumps(GUIDE))
    recordings.write_text(json.dumps(RECORDINGS))
    pictures.write_text(json.dumps(PICTURES))
    index.write_text(json.dumps({"streets": ROWS}))
    first, second = tmp_path / "1.json", tmp_path / "2.json"

    write_stories(guide, recordings, pictures, index, URL, first)
    write_stories(guide, recordings, pictures, index, URL, second)

    assert first.read_bytes() == second.read_bytes()
    assert json.loads(first.read_text()) == build_stories(GUIDE, RECORDINGS, PICTURES, ROWS, URL)
