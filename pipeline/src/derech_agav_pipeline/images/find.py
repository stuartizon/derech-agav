"""Find an image for each story that has none yet: its Wikidata entry's picture on Commons.

For each story not in the images file, Wikidata is searched by its English and Hebrew names,
Claude picks the entry the story is about from what's found, or none, and that entry's picture
is added to the file, if its licence lets the app show it with a credit. The file is then
checked, and edited, by hand. A story with no image is left out, so each run asks about it again.
"""

import json
import re
import sys
from collections.abc import Callable
from pathlib import Path
from typing import Protocol

from .wikimedia import WikimediaError

type PickAll = Callable[[dict[str, dict]], dict[str, str | None]]

# Wikidata entries that are only names or lists of things with a name, never what a story is about.
_NAMES = {
    "Q202444",  # given name
    "Q12308941",  # male given name
    "Q11879590",  # female given name
    "Q3409032",  # unisex given name
    "Q101352",  # family name
    "Q4167410",  # Wikimedia disambiguation page
    "Q4167836",  # Wikimedia category
    "Q13442814",  # scholarly article
}
_PERSON = "Q5"

_TITLES = re.compile(
    r"^(Rabbi|Rav|Rabban|Rebbe|Dr\.|Prof\.|General|Lord|Sir|Judge|Captain|Colonel)\s+"
)
_HE_TITLES = {"הרב", "רבי", "רב", "רבן", 'ד"ר', "דר", "דר'", "פרופ'", "פרופסור", "האלוף", "השופט"}
_POINTS = re.compile(r"[֑-ׇ]")


class Wikimedia(Protocol):
    def search(self, text: str, language: str) -> list[str]: ...
    def entities(self, ids: list[str]) -> dict[str, dict]: ...
    def files(self, names: list[str]) -> dict[str, dict]: ...


def candidates(story: dict, wikimedia: Wikimedia) -> list[dict]:
    """The Wikidata entries found by the story's English and Hebrew names, best first."""
    names = [(_TITLES.sub("", story["name"]).strip(), "en"), (hebrew(story["he_name"]), "he")]
    # A name that was only a title leaves nothing to search for.
    ids = list(
        dict.fromkeys(
            id for name, language in names if name for id in wikimedia.search(name, language)
        )
    )
    entities = wikimedia.entities(ids) if ids else {}
    found = []
    for id in ids:
        entity = entities.get(id, {})
        if set(_values(entity, "P31")) & _NAMES or not entity:
            continue
        found.append(_candidate(id, entity))
    return found


def _candidate(id: str, entity: dict) -> dict:
    """What Claude is told about a Wikidata entry, and where its picture is."""
    return {
        "id": id,
        "label": entity.get("labels", {}).get("en", {}).get("value"),
        "description": entity.get("descriptions", {}).get("en", {}).get("value"),
        "person": _PERSON in _values(entity, "P31"),
        "born": next(iter(_values(entity, "P569")), None),
        "died": next(iter(_values(entity, "P570")), None),
        "image": next(iter(_values(entity, "P18")), None),
    }


def hebrew(heading: str) -> str:
    """A street guide heading, "surname, given name, title", as a name in the usual order."""
    parts = [p.strip() for p in _POINTS.sub("", heading).split(",")]
    parts = [p for p in parts if p and p not in _HE_TITLES]
    words = (parts[1:] + parts[:1]) if len(parts) > 1 else parts
    return " ".join(w for w in " ".join(words).split() if w not in _HE_TITLES)


def _values(entity: dict, property: str) -> list:
    values = []
    for claim in entity.get("claims", {}).get(property, []):
        value = claim["mainsnak"].get("datavalue", {}).get("value")
        if isinstance(value, dict):
            value = value.get("id") or value.get("time")
        if value is not None:
            values.append(value)
    return values


def usable(licence: str | None) -> bool:
    """Whether a Commons licence lets the app show a picture, cropped, with a credit."""
    name = (licence or "").lower().replace("-", " ")
    if re.search(r"\b(nc|nd)\b", name):
        return False
    return name.startswith(("public domain", "pd", "cc0", "no restrictions", "attribution")) or (
        name.startswith("cc by")
    )


def find_images(
    guide_path: Path,
    images_path: Path,
    wikimedia: Wikimedia,
    pick_all: PickAll,
    names: list[str] | None = None,
) -> dict[str, dict]:
    """Add an image for each story, or each named story, not yet in the images file.

    Images are listed by the story's ID, with its English name to read by. Entries already in
    the file are kept as they are. Returns the entries added.
    """
    stories = json.loads(guide_path.read_text())["entries"]
    if names is not None:
        known = {e["name"] for e in stories} | {e["he_name"] for e in stories}
        unknown = sorted(set(names) - known)
        if unknown:
            raise ValueError(f"No story is named {', '.join(unknown)}")
    images: dict[str, dict] = {}
    if images_path.exists():
        images = json.loads(images_path.read_text())["images"]

    def wanted(story: dict) -> bool:
        named = names is None or story["name"] in names or story["he_name"] in names
        return named and str(story["id"]) not in images

    found: dict[str, list[dict]] = {}
    for story in (s for s in stories if wanted(s)):
        try:
            found[str(story["id"])] = candidates(story, wikimedia)
        except WikimediaError as error:
            print(f"Couldn't look up {story['he_name']}: {error}", file=sys.stderr)
    requests = {
        str(s["id"]): {"story": s, "candidates": found[str(s["id"])]}
        for s in stories
        if found.get(str(s["id"]))
    }
    picks = pick_all(requests)
    pictured = {
        key: entry["image"]
        for key, wikidata in picks.items()
        for entry in requests[key]["candidates"]
        if entry["id"] == wikidata and entry["image"]
    }
    files = wikimedia.files(sorted(set(pictured.values()))) if pictured else {}
    added = {}
    for story in stories:
        file = pictured.get(str(story["id"]))
        if file and file in files and usable(files[file]["licence"]):
            added[str(story["id"])] = {"name": story["name"], "file": file.replace(" ", "_")}
    write_images(images_path, images | added, stories)
    return added


def write_images(path: Path, images: dict[str, dict], stories: list[dict]) -> None:
    """Write the images of the stories still in the guide, by story ID, in the guide's order."""
    ordered = {str(s["id"]): images[str(s["id"])] for s in stories if str(s["id"]) in images}
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps({"images": ordered}, ensure_ascii=False, indent=2) + "\n")
