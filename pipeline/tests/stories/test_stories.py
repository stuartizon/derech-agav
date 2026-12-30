"""Tests for building the stories file the app reads."""

import json
from pathlib import Path

from derech_agav_pipeline.stories.build import build_stories, write_stories


def english(id: int, he_name: str, name: str, text: str, **rest: str) -> dict:
    return {"id": id, "he_name": he_name, "name": name, "text": text, **rest}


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
    subgroup="hebrew-poets",
)
SHABAZI = english(
    1801,
    "שבזי, שלום",
    "Shalom Shabazi",
    "Poet of Yemenite Jewry.",
    subgroup="poets-of-long-ago",
)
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
GROUPS = {
    "groups": [
        {
            "id": "artists-and-writers",
            "name": "Artists and writers",
            "color": "#1F7F80",
            "image": "f00d",
            "subgroups": [
                {"id": "hebrew-poets", "name": "Hebrew poets"},
                {"id": "poets-of-long-ago", "name": "Poets of long ago"},
            ],
        },
    ]
}
RECORDINGS = {
    "recordings": {
        "240": recording("b1", 40.5) | {"opus_sha256": "o1"},
        "1801": recording("s1", 30.25),
        "410": recording("h1", 20.0),
    }
}
IMAGES = {
    "images": {
        "240": {
            "sha256": "p1",
            "small_sha256": "q1",
            "source": "https://commons.wikimedia.org/wiki/File:Bialik.jpg",
            "author": "Avraham Soskin",
            "licence": "Public domain",
        },
    }
}
ROWS = [
    row("ביאליק", 300, 240),
    row("שבזי", 900, 1801),
    # Touching streets share an ID, and a bridge on a street may have no entry of its own.
    row("גשר שבזי", 900, None),
    row("סמטת שבזי", 901, 1801),
    row("אבוקה", 100, 6),
    row("1063", 1063, None),
]


def test_gives_each_story_its_text_recording_image_and_street_ids() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, ROWS, SORT_NAMES, GROUPS)

    assert stories["format"] == 5
    bialik = next(s for s in stories["stories"] if s["id"] == 240)
    assert bialik == {
        "id": 240,
        "name": "Hayim Nahman Bialik",
        "sort_name": "Bialik, Hayim Nahman",
        "subgroup": "hebrew-poets",
        "text": "Bialik Street is named for Hayim Nahman Bialik, poet and translator. "
        "Born in Ukraine.",
        # Only hashes: the app finds the files from the manifest's base address.
        "recording": {"sha256": "o1", "extension": "ogg", "seconds": 40.5},
        # Only what the app shows, not where the image came from.
        "image": {
            "key": "q1",
            "credit": {"author": "Avraham Soskin", "licence": "Public domain"},
        },
        "streets": [300],
    }


def test_plays_the_original_mp3_of_a_story_with_no_opus() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, ROWS, SORT_NAMES, GROUPS)

    shabazi = next(s for s in stories["stories"] if s["id"] == 1801)
    assert shabazi["recording"] == {"sha256": "s1", "extension": "mp3", "seconds": 30.25}


def test_gives_an_image_its_caption_where_it_has_one() -> None:
    captioned = {"images": {"240": {**IMAGES["images"]["240"], "caption": "At his desk"}}}

    stories = build_stories(GUIDE, HEBREW, RECORDINGS, captioned, ROWS, SORT_NAMES, GROUPS)

    bialik = next(s for s in stories["stories"] if s["id"] == 240)
    assert bialik["image"] == {
        "key": "q1",
        "caption": "At his desk",
        "credit": {"author": "Avraham Soskin", "licence": "Public domain"},
    }


def test_shows_the_original_of_an_image_with_no_smaller_file_and_a_painted_one_has_no_credit() -> (
    None
):
    painted = {"images": {"240": {"sha256": "p1", "caption": "At his desk"}}}

    stories = build_stories(GUIDE, HEBREW, RECORDINGS, painted, ROWS, SORT_NAMES, GROUPS)

    bialik = next(s for s in stories["stories"] if s["id"] == 240)
    assert bialik["image"] == {"key": "p1", "caption": "At his desk"}


def test_lists_each_street_id_once_in_order() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, ROWS, SORT_NAMES, GROUPS)

    shabazi = next(s for s in stories["stories"] if s["id"] == 1801)
    assert shabazi["streets"] == [900, 901]
    assert shabazi["text"] == "Poet of Yemenite Jewry."
    # A story with no image has none in the file, and the app shows its initials.
    assert "image" not in shabazi


def test_sorts_a_story_by_its_hand_written_sort_name_where_it_has_one() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, ROWS, SORT_NAMES, GROUPS)

    shabazi = next(s for s in stories["stories"] if s["id"] == 1801)
    assert shabazi["sort_name"] == "Shabazi"


def test_gives_the_groups_and_each_story_its_subgroup() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, ROWS, SORT_NAMES, GROUPS)

    assert stories["groups"] == GROUPS["groups"]
    assert [s["subgroup"] for s in stories["stories"]] == ["hebrew-poets", "poets-of-long-ago"]


def test_leaves_out_stories_with_no_recording_or_no_street() -> None:
    stories = build_stories(GUIDE, HEBREW, RECORDINGS, IMAGES, ROWS, SORT_NAMES, GROUPS)

    # Sorted by ID, so the file only changes when the stories do.
    assert [s["id"] for s in stories["stories"]] == [240, 1801]


def test_writes_the_same_bytes_for_the_same_stories(tmp_path: Path) -> None:
    guide, recordings, index = tmp_path / "guide.json", tmp_path / "rec.json", tmp_path / "i.json"
    images, he, sort_names = tmp_path / "images.json", tmp_path / "he.json", tmp_path / "sort.json"
    guide.write_text(json.dumps(GUIDE))
    he.write_text(json.dumps(HEBREW))
    sort_names.write_text(json.dumps(SORT_NAMES))
    groups = tmp_path / "groups.json"
    groups.write_text(json.dumps(GROUPS))
    recordings.write_text(json.dumps(RECORDINGS))
    images.write_text(json.dumps(IMAGES))
    index.write_text(json.dumps({"streets": ROWS}))
    first, second = tmp_path / "1.json", tmp_path / "2.json"

    write_stories(guide, he, recordings, images, index, sort_names, groups, first)
    write_stories(guide, he, recordings, images, index, sort_names, groups, second)

    assert first.read_bytes() == second.read_bytes()
    assert json.loads(first.read_text()) == build_stories(
        GUIDE, HEBREW, RECORDINGS, IMAGES, ROWS, SORT_NAMES, GROUPS
    )
