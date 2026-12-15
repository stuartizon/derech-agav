"""Find a real picture for each story: its Wikidata entry's picture on Wikimedia Commons.

For each story, Wikidata is searched by its English and Hebrew names, Claude picks the entry the
story is about from what's found, or none, and that entry's picture is cropped square and
credited, if its licence lets the app show it with a credit.

Each story's result records a hash of what it was found from: the story, Claude's prompt and
model. A run only looks up stories whose hash isn't in the file yet, so after the first run it's
cheap to re-run when a few stories change.
"""

import hashlib
import json
import re
import sys
from collections.abc import Callable
from pathlib import Path
from typing import Any, Protocol

from .crop import SIZE, square_picture
from .pick import MODELS, PROMPT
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
    def picture(self, file: str) -> dict: ...
    def download(self, url: str) -> bytes: ...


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


def find_pictures(
    guide_path: Path,
    pictures_path: Path,
    out: Path,
    wikimedia: Wikimedia,
    pick_all: PickAll,
    public_url: str,
    names: list[str] | None = None,
    again: bool = False,
    choices: dict[str, dict] | None = None,
) -> dict:
    """Find the stories' pictures, or only the named ones', and write them to `pictures_path`.

    Writes each new picture to `out` as <sha256>.webp, for uploading to R2 under app/pictures/.
    Stories already looked up are kept as they are, unless they've changed, or they're named and
    `again` is set. A story in `choices`, by its Hebrew name, gets the Commons `file` chosen for
    it, or no picture for None, only its `part` if given, and Claude is never asked about it.
    """
    choices = choices or {}
    stories = [e for e in json.loads(guide_path.read_text())["entries"]]
    if names is not None:
        known = {e["name"] for e in stories} | {e["he_name"] for e in stories}
        unknown = sorted(set(names) - known)
        if unknown:
            raise ValueError(f"No story is named {', '.join(unknown)}")
    done: dict[str, dict] = {}
    if pictures_path.exists():
        done = json.loads(pictures_path.read_text())["pictures"]

    def wanted(story: dict) -> bool:
        named = names is None or story["name"] in names or story["he_name"] in names
        if not named or story["he_name"] in choices:
            return False
        previous = done.get(story["he_name"])
        return previous is None or previous["input_hash"] != input_hash(story) or again

    found: dict[str, list[dict]] = {}
    for story in (s for s in stories if wanted(s)):
        try:
            found[story["he_name"]] = candidates(story, wikimedia)
        except WikimediaError as error:
            # Left out, so the next run looks it up again.
            print(f"Couldn't look up {story['he_name']}: {error}", file=sys.stderr)
    todo = [s for s in stories if s["he_name"] in found]
    requests = {
        s["he_name"]: {"story": s, "candidates": found[s["he_name"]]}
        for s in todo
        if found[s["he_name"]]
    }
    picks = pick_all(requests)

    out.mkdir(parents=True, exist_ok=True)
    for n, story in enumerate(todo):
        key = story["he_name"]
        if key in requests and key not in picks:
            continue  # Claude couldn't answer, so the next run asks again.
        wikidata = picks.get(key)
        entry = next((c for c in found[key] if c["id"] == wikidata), None)
        done[key] = {
            "input_hash": input_hash(story),
            "wikidata": wikidata,
            "picture": _picture(entry, wikimedia, out, public_url) if entry else None,
            "picture_size": SIZE,
        }
        if n % 50 == 0:
            _write(pictures_path, done, stories)
    _crop_again(done, wikimedia, out, public_url)
    _choose(done, choices, stories, wikimedia, out, public_url)
    _write(pictures_path, done, stories)
    return done


def _choose(
    done: dict[str, dict],
    choices: dict[str, dict],
    stories: list[dict],
    wikimedia: Wikimedia,
    out: Path,
    public_url: str,
) -> None:
    """Gives each story with a chosen picture that picture, unless it already has it."""

    def applied(found: dict, choice: dict) -> bool:
        return (
            found.get("chosen", "") == _chosen(choice)
            and found.get("part") == choice.get("part")
            and found.get("picture_size") == SIZE
        )

    changed = [
        s
        for s in stories
        if s["he_name"] in choices
        and not applied(done.get(s["he_name"], {}), choices[s["he_name"]])
    ]
    ids = sorted(
        {
            done[s["he_name"]]["wikidata"]
            for s in changed
            if done.get(s["he_name"], {}).get("wikidata")
        }
    )
    entities = wikimedia.entities(ids) if ids else {}
    for story in changed:
        key = story["he_name"]
        choice = choices[key]
        file, part = _chosen(choice), choice.get("part")
        previous = done.get(key, {})
        entity = entities.get(previous.get("wikidata") or "")
        # A face is looked for only in a person's picture, or when who it's about isn't known.
        person = entity is None or _PERSON in _values(entity, "P31")
        try:
            if "image" in choice:
                picture = _saved_picture(choice, out, public_url)
            elif file:
                picture = _picture(
                    {"image": file, "person": person}, wikimedia, out, public_url, part
                )
            else:
                picture = None
        except WikimediaError as error:
            # The story keeps the picture it had, and the next run tries again.
            print(f"Couldn't use the picture chosen for {key}: {error}", file=sys.stderr)
            continue
        if file and picture is None:
            print(f"The licence of the picture chosen for {key} can't be met", file=sys.stderr)
            continue
        done[key] = {
            "input_hash": input_hash(story),
            "wikidata": previous.get("wikidata"),
            "chosen": file,
            **({"part": part} if part else {}),
            "picture": picture,
            "picture_size": SIZE,
        }


def _chosen(choice: dict) -> str | None:
    """What was chosen: a Commons file's name, or the path of a picture saved in the repo."""
    return choice["image"] if "image" in choice else choice["file"]


def _saved_picture(choice: dict, out: Path, public_url: str) -> dict:
    """A picture saved in the repo, cropped to the part chosen, with the credit written for it.

    For pictures that aren't on Commons, such as a public domain manuscript a library shares
    itself, so the part chosen is all that's kept and no face is looked for.
    """
    part = choice.get("part")
    webp = square_picture(
        Path(choice["image"]).read_bytes(), faces=False, part=tuple(part) if part else None
    )
    sha256 = hashlib.sha256(webp).hexdigest()
    (out / f"{sha256}.webp").write_bytes(webp)
    return {
        "url": f"{public_url}/app/pictures/{sha256}.webp",
        "sha256": sha256,
        "credit": choice["credit"],
    }


def _crop_again(done: dict[str, dict], wikimedia: Wikimedia, out: Path, public_url: str) -> None:
    """Crops the pictures cropped at another size again, from the entries Claude picked."""
    older = {
        key: found
        for key, found in done.items()
        if found["picture"] and found.get("picture_size") != SIZE and "chosen" not in found
    }
    if not older:
        return
    print(f"Cropping {len(older)} pictures again at {SIZE} pixels", flush=True)
    entities = wikimedia.entities(sorted({found["wikidata"] for found in older.values()}))
    for found in older.values():
        entity = entities.get(found["wikidata"])
        if entity:
            found["picture"] = _picture(
                _candidate(found["wikidata"], entity), wikimedia, out, public_url
            )
            found["picture_size"] = SIZE


def _picture(
    entry: dict, wikimedia: Wikimedia, out: Path, public_url: str, part: list | None = None
) -> dict | None:
    if not entry["image"]:
        return None
    file = wikimedia.picture(entry["image"])
    if not usable(file["licence"]):
        return None
    webp = square_picture(
        wikimedia.download(file["url"]), faces=entry["person"], part=tuple(part) if part else None
    )
    sha256 = hashlib.sha256(webp).hexdigest()
    (out / f"{sha256}.webp").write_bytes(webp)
    return {
        "url": f"{public_url}/app/pictures/{sha256}.webp",
        "sha256": sha256,
        "credit": {
            "author": file["author"],
            "licence": file["licence"],
            "licence_url": file["licence_url"],
            "source": file["page"],
        },
    }


def input_hash(story: dict) -> str:
    """A hash of everything a story's picture depends on: the story, the prompt and the model."""
    inputs: dict[str, Any] = {
        "he_name": story["he_name"],
        "name": story["name"],
        "text": story["text"],
        "prompt": PROMPT,
        "models": MODELS,
    }
    return hashlib.sha256(json.dumps(inputs, ensure_ascii=False).encode()).hexdigest()


def _write(path: Path, done: dict[str, dict], stories: list[dict]) -> None:
    """Write the pictures of the stories still in the guide, in the guide's order."""
    pictures = {s["he_name"]: done[s["he_name"]] for s in stories if s["he_name"] in done}
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps({"pictures": pictures}, ensure_ascii=False, indent=2) + "\n")
