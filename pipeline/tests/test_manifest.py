"""Tests for writing the manifest that points the app to the current stories file."""

import hashlib
import json
from pathlib import Path

from derech_agav_pipeline.stories.manifest import missing_recordings, write_manifest

STORIES = {
    "format": 1,
    "stories": [
        {
            "id": "ביאליק, חיים נחמן",
            "name": "Hayim Nahman Bialik",
            "text": "Poet.",
            "recording": {
                "url": "https://r2.example/app/audio/b1.mp3",
                "sha256": "b1",
                "seconds": 4,
            },
            "streets": [300],
        },
        {
            "id": "שבזי, שלום",
            "name": "Shalom Shabazi",
            "text": "Poet.",
            "recording": {
                "url": "https://r2.example/app/audio/s1.mp3",
                "sha256": "s1",
                "seconds": 3,
            },
            "streets": [900],
        },
    ],
}


def test_points_to_the_stories_file_by_its_address_and_hash(tmp_path: Path) -> None:
    stories = tmp_path / "stories.json"
    stories.write_text(json.dumps(STORIES))
    sha256 = hashlib.sha256(stories.read_bytes()).hexdigest()
    out = tmp_path / "manifest.json"

    write_manifest(stories, "https://r2.example", out)

    assert json.loads(out.read_text()) == {
        "format": 1,
        "stories": {"url": f"https://r2.example/app/stories/{sha256}.json", "sha256": sha256},
    }


def test_lists_the_recordings_r2_does_not_have(tmp_path: Path) -> None:
    stories = tmp_path / "stories.json"
    stories.write_text(json.dumps(STORIES))

    missing = missing_recordings(stories, exists=lambda url: url.endswith("b1.mp3"))

    assert missing == ["https://r2.example/app/audio/s1.mp3"]
