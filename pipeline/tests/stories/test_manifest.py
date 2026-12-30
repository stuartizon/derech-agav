"""Tests for writing the manifest that points the app to the current stories file."""

import hashlib
import json
from pathlib import Path

from derech_agav_pipeline.stories.manifest import map_entry, missing_files, write_manifest

STORIES = {
    "format": 5,
    "stories": [
        {
            "id": "ביאליק, חיים נחמן",
            "name": "Hayim Nahman Bialik",
            "text": "Poet.",
            "recording": {"sha256": "b1", "extension": "ogg", "seconds": 4},
            "image": {"key": "p1", "credit": {"author": "Soskin", "licence": "CC0"}},
            "streets": [300],
        },
        {
            "id": "שבזי, שלום",
            "name": "Shalom Shabazi",
            "text": "Poet.",
            "recording": {"sha256": "s1", "extension": "mp3", "seconds": 3},
            "streets": [900],
        },
    ],
}


def test_points_to_the_stories_file_by_its_hash(tmp_path: Path) -> None:
    stories = tmp_path / "stories.json"
    stories.write_text(json.dumps(STORIES))
    sha256 = hashlib.sha256(stories.read_bytes()).hexdigest()
    out = tmp_path / "manifest.json"

    write_manifest(stories, out)

    assert json.loads(out.read_text()) == {"format": 5, "stories": {"sha256": sha256}}


def test_lists_the_recordings_and_images_r2_does_not_have(tmp_path: Path) -> None:
    stories = tmp_path / "stories.json"
    stories.write_text(json.dumps(STORIES))

    missing = missing_files(stories, exists=lambda name: name == "b1.ogg")

    assert missing == ["p1.webp", "s1.mp3"]


def test_names_the_groups_images_that_arent_on_r2(tmp_path: Path) -> None:
    stories = tmp_path / "stories.json"
    groups = [{"id": "poets", "image": "p1"}, {"id": "places", "image": "g1"}]
    stories.write_text(json.dumps(STORIES | {"groups": groups}))

    missing = missing_files(stories, exists=lambda name: name != "g1.webp")

    assert missing == ["g1.webp"]


def test_points_to_the_map_by_the_hashes_of_its_tiles_street_shapes_and_style(
    tmp_path: Path,
) -> None:
    stories = tmp_path / "stories.json"
    stories.write_text(json.dumps(STORIES))
    style = tmp_path / "style.json"
    style.write_text('{"version": 8}')
    out = tmp_path / "manifest.json"

    write_manifest(stories, out, map_entry(style, tiles="t1", street_shapes="s1", current=None))

    assert json.loads(out.read_text())["map"] == {
        "tiles": {"sha256": "t1"},
        "street_shapes": {"sha256": "s1"},
        "style": {"sha256": hashlib.sha256(style.read_bytes()).hexdigest()},
    }


CURRENT = {
    "format": 5,
    "stories": {"sha256": "old"},
    "map": {
        "tiles": {"sha256": "t0"},
        "street_shapes": {"sha256": "s0"},
        "style": {"sha256": "y0"},
    },
}


def test_keeps_the_published_tiles_and_street_shapes_when_the_map_was_not_built_again(
    tmp_path: Path,
) -> None:
    style = tmp_path / "style.json"
    style.write_text('{"version": 8, "name": "new"}')

    entry = map_entry(style, tiles=None, street_shapes=None, current=CURRENT)

    # The style is the one in the repo, since it's published without building the map again.
    assert entry == {
        "tiles": {"sha256": "t0"},
        "street_shapes": {"sha256": "s0"},
        "style": {"sha256": hashlib.sha256(style.read_bytes()).hexdigest()},
    }


def test_has_no_map_until_one_has_been_built(tmp_path: Path) -> None:
    style = tmp_path / "style.json"
    style.write_text('{"version": 8}')

    assert map_entry(style, tiles=None, street_shapes=None, current=None) is None
    assert map_entry(style, tiles=None, street_shapes=None, current={"format": 5}) is None
