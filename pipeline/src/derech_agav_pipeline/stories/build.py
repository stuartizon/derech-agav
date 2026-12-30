"""Build the stories file the app reads.

Each story is a street guide entry, with its permanent `id`, the entry's number, the English name
of who or what it's about (`name`), the name My Tel Aviv sorts it by (`sort_name`), the ID of the
subgroup My Tel Aviv shows it in (`subgroup`), its English text starting with its opening (`text`),
its recording (`recording`: its file's `sha256` and `extension`, and its `seconds`), its image if
it has one (`image`: its SHA-256 in `key`, and its `credit` and `caption`, if it has them), and the
permanent IDs of the streets that tell it (`streets`). The app finds the story for the
street you're on by the street's ID. Recordings and images are on R2 under their SHA-256, so the
file gives no addresses: the app makes them from the base address in the manifest.

The file also has the `groups` My Tel Aviv shows the stories in, in order. Each has its `id`,
its `name`, its `color`, the SHA-256 of its `image`, and its `subgroups`, each
with an `id` and a `name`.

Only stories the app can play go in: those with a recording and at least one street. `format`
says which shape the file has, so an app never reads a shape it doesn't understand.
"""

import json
from pathlib import Path

from .sort_name import is_person, sort_name

FORMAT = 5


def build_stories(
    guide: dict,
    hebrew: dict,
    recordings: dict,
    images: dict,
    rows: list[dict],
    sort_names: dict,
    groups: dict,
) -> dict:
    """The stories, from the translated guide, the Hebrew guide, recordings, images,
    the street index, the sort names written by hand and the story groups."""
    recorded = recordings["recordings"]
    listed = images["images"]
    people = {entry["id"] for entry in hebrew["entries"] if is_person(entry)}
    by_hand = {int(key): entry["sort_name"] for key, entry in sort_names["sort_names"].items()}
    streets: dict[int, set[int]] = {}
    for row in rows:
        if row["story"]:
            streets.setdefault(row["story"], set()).add(row["id"])
    stories = [
        {
            "id": entry["id"],
            "name": entry["name"],
            "sort_name": by_hand.get(entry["id"])
            or sort_name(entry["name"], person=entry["id"] in people),
            "subgroup": entry["subgroup"],
            "text": _opened_text(entry),
            "recording": _recording(recorded[key]),
            **({"image": _image(listed[key])} if key in listed else {}),
            "streets": sorted(streets[entry["id"]]),
        }
        for entry in guide["entries"]
        for key in [str(entry["id"])]
        if key in recorded and entry["id"] in streets
    ]
    return {
        "format": FORMAT,
        "groups": groups["groups"],
        "stories": sorted(stories, key=lambda story: story["id"]),
    }


def write_stories(
    guide_path: Path,
    hebrew_path: Path,
    recordings_path: Path,
    images_path: Path,
    index_path: Path,
    sort_names_path: Path,
    groups_path: Path,
    out: Path,
) -> dict:
    """Build the stories from these files and write them to `out`. Returns the stories."""
    stories = build_stories(
        json.loads(guide_path.read_text()),
        json.loads(hebrew_path.read_text()),
        json.loads(recordings_path.read_text()),
        json.loads(images_path.read_text()),
        json.loads(index_path.read_text())["streets"],
        json.loads(sort_names_path.read_text()),
        json.loads(groups_path.read_text()),
    )
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(stories, ensure_ascii=False, separators=(",", ":")))
    return stories


def _opened_text(entry: dict) -> str:
    """The entry's text, starting with its opening in place of the start of the text it replaces.

    The opening says the street and who or what it's named after.
    """
    text = entry["text"]
    opening = entry.get("opening")
    if not opening:
        return text
    rest = text.removeprefix(entry.get("replaces", "")).lstrip()
    return f"{opening} {rest}" if rest else opening


def _recording(recording: dict) -> dict:
    """The file the app plays, and its length: the recording's Opus, or its original MP3 if it has
    none. The file's extension says which, so a story can go back to its MP3 without a new app."""
    opus = recording.get("opus_sha256")
    return {
        "sha256": opus or recording["sha256"],
        "extension": "ogg" if opus else "mp3",
        "seconds": recording["seconds"],
    }


def _image(image: dict) -> dict:
    """The image's key, and its caption and credit, if it has them, which is all the app needs.
    The key is the name on R2, the SHA-256, of its smaller file, or of its original if it has none,
    so a story can go back to its original. A story's new image has a new one, and the app
    downloads it."""
    return {
        "key": image.get("small_sha256", image["sha256"]),
        **({"caption": image["caption"]} if "caption" in image else {}),
        **(
            {"credit": {"author": image["author"], "licence": image["licence"]}}
            if "licence" in image
            else {}
        ),
    }
