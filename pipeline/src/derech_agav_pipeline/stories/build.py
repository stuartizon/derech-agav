"""Build the stories file the app reads.

Each story is a street guide entry, with its permanent `id`, the entry's number, the English name
of who or what it's about (`name`), the name My Tel Aviv sorts it by (`sort_name`), its English
text starting with its opening (`text`), its recording (`recording`: `sha256` and `seconds`), its
picture if it has one (`picture`: its SHA-256 in `key`, its `credit`, and its `caption`, if it has
one), and the permanent IDs of the streets that tell it (`streets`). The app finds the story for
the street you're on by the street's ID. Recordings and pictures are on R2 under their SHA-256, so
the file gives no addresses: the app makes them from the base address in the manifest.

Only stories the app can play go in: those with a recording and at least one street. `format`
says which shape the file has, so an app never reads a shape it doesn't understand.
"""

import hashlib
import json
from pathlib import Path

from .sort_name import is_person, sort_name

FORMAT = 3


def build_stories(
    guide: dict,
    hebrew: dict,
    recordings: dict,
    images: dict,
    picture_keys: dict[str, str],
    rows: list[dict],
    sort_names: dict,
) -> dict:
    """The stories, from the translated guide, the Hebrew guide, recordings, images,
    each picture's key, the street index and the sort names written by hand."""
    recorded = recordings["recordings"]
    pictured = images["images"]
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
            "text": _opened_text(entry),
            "recording": {
                "sha256": recorded[key]["sha256"],
                "seconds": recorded[key]["seconds"],
            },
            **({"picture": _picture(pictured[key], picture_keys[key])} if key in pictured else {}),
            "streets": sorted(streets[entry["id"]]),
        }
        for entry in guide["entries"]
        for key in [str(entry["id"])]
        if key in recorded and entry["id"] in streets
    ]
    return {"format": FORMAT, "stories": sorted(stories, key=lambda story: story["id"])}


def write_stories(
    guide_path: Path,
    hebrew_path: Path,
    recordings_path: Path,
    images_path: Path,
    pictures: Path,
    index_path: Path,
    sort_names_path: Path,
    out: Path,
) -> dict:
    """Build the stories from these files and write them to `out`. Returns the stories."""
    images = json.loads(images_path.read_text())
    stories = build_stories(
        json.loads(guide_path.read_text()),
        json.loads(hebrew_path.read_text()),
        json.loads(recordings_path.read_text()),
        images,
        picture_keys(images, pictures),
        json.loads(index_path.read_text())["streets"],
        json.loads(sort_names_path.read_text()),
    )
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(stories, ensure_ascii=False, separators=(",", ":")))
    return stories


def picture_keys(images: dict, pictures: Path) -> dict[str, str]:
    """Each picture's name on R2, without its extension, by its story's ID: its SHA-256. So a new
    picture for a story has a new name, and the app downloads it."""
    return {
        key: hashlib.sha256((pictures / f"{key}.webp").read_bytes()).hexdigest()
        for key in images["images"]
    }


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


def _picture(image: dict, key: str) -> dict:
    """The picture's key, caption, if it has one, and credit, which is all the app needs."""
    return {
        "key": key,
        **({"caption": image["caption"]} if "caption" in image else {}),
        "credit": {"author": image["author"], "licence": image["licence"]},
    }
