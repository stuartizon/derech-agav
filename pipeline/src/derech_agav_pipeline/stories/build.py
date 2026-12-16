"""Build the stories file the app reads.

Each story is a street guide entry, with its `id` (the entry's Hebrew heading, which is unique
and rarely changes), the English name of who or what it's about (`name`), its English text
starting with its opening (`text`), its recording (`recording`: `url`, `sha256` and
`seconds`), its picture if it has one (`picture`: `url`, `sha256` and its `credit`), and the
permanent IDs of the streets that tell it (`streets`). The app finds the
story for the street you're on by the street's ID.

Only stories the app can play go in: those with a recording and at least one street. `format`
says which shape the file has, so an app never reads a shape it doesn't understand.
"""

import json
from pathlib import Path

FORMAT = 1


def build_stories(
    guide: dict, recordings: dict, pictures: dict, rows: list[dict], public_url: str
) -> dict:
    """The stories, from the translated guide, its recordings, pictures and the street index.

    Recordings and pictures are on R2 under their SHA-256, so their addresses are made here, from
    the bucket's `public_url`, and nothing else has to change when it does.
    """
    recorded = recordings["recordings"]
    pictured = {
        key: {"url": f"{public_url}/app/pictures/{found['picture']['sha256']}.webp"}
        | found["picture"]
        for key, found in pictures["pictures"].items()
        if found["picture"]
    }
    streets: dict[str, set[int]] = {}
    for row in rows:
        if row["guide_entry"]:
            streets.setdefault(row["guide_entry"], set()).add(row["id"])
    stories = [
        {
            "id": entry["he_name"],
            "name": entry["name"],
            "text": _opened_text(entry),
            "recording": {
                "url": f"{public_url}/app/audio/{recorded[entry['he_name']]['sha256']}.mp3",
                "sha256": recorded[entry["he_name"]]["sha256"],
                "seconds": recorded[entry["he_name"]]["seconds"],
            },
            **({"picture": pictured[entry["he_name"]]} if entry["he_name"] in pictured else {}),
            "streets": sorted(streets[entry["he_name"]]),
        }
        for entry in guide["entries"]
        if entry["he_name"] in recorded and entry["he_name"] in streets
    ]
    return {"format": FORMAT, "stories": sorted(stories, key=lambda story: story["id"])}


def write_stories(
    guide_path: Path,
    recordings_path: Path,
    pictures_path: Path,
    index_path: Path,
    public_url: str,
    out: Path,
) -> dict:
    """Build the stories from these files and write them to `out`. Returns the stories."""
    stories = build_stories(
        json.loads(guide_path.read_text()),
        json.loads(recordings_path.read_text()),
        json.loads(pictures_path.read_text()),
        json.loads(index_path.read_text())["streets"],
        public_url,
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
