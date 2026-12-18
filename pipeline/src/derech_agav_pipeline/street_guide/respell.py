"""Respell the translated street guide so its names follow the streets' English names.

The street index has our own English name for every street. The translation came first and
spells many names its own way, so this asks Claude, entry by entry, which names in the
English to respell: the person or place the entry is about, as their streets spell it, and
other streets, or their namesakes, that the Hebrew text mentions. Claude answers with the
changes only, not the whole text, so it's cheap, and the code makes them.

Each respelled entry records a hash of the spellings it followed, the prompt and the model,
so a run only asks again about entries whose streets' names have changed.
"""

import hashlib
import json
import re
from collections.abc import Callable, Iterable, Mapping
from concurrent.futures import ThreadPoolExecutor, as_completed
from difflib import SequenceMatcher
from functools import cache
from pathlib import Path
from typing import Any

from .translate import MODEL

PROMPT = """\
You check the English translation of an entry in the Tel Aviv-Yafo Municipality's street \
guide, so that its names are spelled the way Tel Aviv's streets are spelled in English.

You get the entry in Hebrew and in English, and two lists:
- "streets": the English names of the streets named after this entry's person, place or \
idea.
- "mentioned": streets whose Hebrew name appears in the Hebrew text, with their English \
names. Many are false alarms: the same letters can be an ordinary word, a month or another \
person, so check what the Hebrew means where it appears.

Return the changes to make to the English name and text, so that the name of a person \
who has a street is spelled as the street spells it.

- People only. Places, groups, events, books, ideas and ordinary words stay as the text \
has them, even when a street is named after them: "Haganah", "Beersheba" and "Mishnah" \
stay, though the streets are HaHagana, Be'er Sheva and HaMishna.
- Change spelling only: the same Hebrew name written in English with other letters, such \
as "Abiasaph" to "Aviasaf", "Neeman" to "Ne'eman" or "Abravanel" to "Abarbanel". Never \
swap one form of a name for another: "King Saul", "Avicenna" and \
"Solomon" stay, even when the street is Shaul HaMelech, Ibn Sina or Shlomo.
- A street name's kind word, such as Boulevard, Square, Road, Alley, Path, Bridge or \
Promenade, belongs to the street, not to the person: respell "Rotschild" to \
"Rothschild", and don't add "Boulevard". Titles such as Dr. or Rabbi stay as the text has \
them.
- Keep the parts of a person's name that the street leaves out: if the street is \
"Dizengoff", "Meir Dizengof" becomes "Meir Dizengoff".
- Each change gives the exact text to find, as whole words, and what to put instead. It \
applies everywhere in the name and text. Give the shortest text that makes the change, \
such as just the surname.
- If nothing needs to change, return no changes."""

_SCHEMA = {
    "type": "object",
    "properties": {
        "changes": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "from": {"type": "string", "description": "Text in the English to change"},
                    "to": {"type": "string", "description": "What to put instead"},
                },
                "required": ["from", "to"],
                "additionalProperties": False,
            },
        }
    },
    "required": ["changes"],
    "additionalProperties": False,
}

# A Hebrew word can carry one or two prefix letters: and, in, the, to, from, that, as.
_PREFIX = "[ובהלמשכ]{0,2}"
_HEBREW_LETTER = "[א-ת]"

type Respell = Callable[[dict, dict, dict], list[dict]]


class ClaudeRespeller:
    """Asks the Claude API which names to respell in one entry."""

    def __init__(self, client: Any = None) -> None:
        if client is None:
            import anthropic

            # Reads ANTHROPIC_API_KEY, or the login from `ant auth login`.
            client = anthropic.Anthropic(max_retries=6)
        self._client = client

    def __call__(self, hebrew: dict, english: dict, spellings: dict) -> list[dict]:
        entry = {
            "hebrew": {"name": hebrew["name"], "text": hebrew["text"]},
            "english": {"name": english["name"], "text": english["text"]},
            **spellings,
        }
        response = self._client.messages.create(
            model=MODEL,
            max_tokens=16000,
            system=PROMPT,
            messages=[{"role": "user", "content": json.dumps(entry, ensure_ascii=False)}],
            output_config={
                "effort": "low",
                "format": {"type": "json_schema", "schema": _SCHEMA},
            },
        )
        if response.stop_reason != "end_turn":
            raise RuntimeError(f"Claude stopped with {response.stop_reason} on {hebrew['name']}")
        text = next(block.text for block in response.content if block.type == "text")
        return [{"from": c["from"], "to": c["to"]} for c in json.loads(text)["changes"]]


def street_spellings(
    entry: dict, rows: Iterable[dict], register: Mapping[int, str], headings: Mapping[int, str]
) -> dict:
    """The English street names an entry's English should follow.

    `streets` are the streets named after the entry. `mentioned` are the other streets
    whose Hebrew name, official name in the `register` (by code), or namesake's surname, from
    the heading of its story in `headings` (by ID), appears in the entry's Hebrew text.
    """
    named = [r for r in rows if r["name_en"]]
    streets = sorted({r["name_en"] for r in named if r["story"] == entry["id"]})
    mentioned = {
        (form, r["name_en"])
        for r in named
        if r["story"] != entry["id"]
        for form in _hebrew_forms(r, register.get(r["id"]), headings.get(r["story"]))
        if _mentions(entry["text"], form)
    }
    return {
        "streets": streets,
        "mentioned": [{"hebrew": h, "english": e} for h, e in sorted(mentioned)],
    }


def official_names(register_path: Path) -> dict[int, str]:
    """The street register's official name for each official code."""
    rows = json.loads(register_path.read_text())["rows"]
    return {row["code"]: row["name"] for row in rows if row["code"] == row["official_code"]}


def apply_changes(english: dict, changes: list[dict]) -> tuple[dict, list[dict]]:
    """Make each change to every whole-word match in the name and text.

    Returns the changed entry, and the changes not made: those whose text wasn't found,
    and those that swap in a different name rather than respell the same one.
    """
    changed, unused = dict(english), []
    for change in changes:
        if not _is_respelling(change["from"], change["to"]):
            unused.append(change)
            continue
        pattern = re.compile(rf"(?<!\w){re.escape(change['from'])}(?!\w)")
        found, to = False, change["to"]
        for field in ("name", "text"):
            new, count = pattern.subn(lambda _, to=to: to, changed[field])
            changed[field], found = new, found or count > 0
        if not found:
            unused.append(change)
    return changed, unused


def respell_guide(
    guide_path: Path,
    index_path: Path,
    register_path: Path,
    en_path: Path,
    respell: Respell,
    names: list[str] | None = None,
    workers: int = 1,
) -> list[tuple[str, dict]]:
    """Respell the translated entries, or only the named ones, and write them back.

    Asks about up to `workers` entries at once, and prints each change as it's made.
    Returns each change made, with the Hebrew name of its entry.
    """
    hebrew = {e["id"]: e for e in json.loads(guide_path.read_text())["entries"]}
    headings = {id: e["name"] for id, e in hebrew.items()}
    rows = json.loads(index_path.read_text())["streets"]
    register = official_names(register_path)
    english = json.loads(en_path.read_text())

    todo = []
    for i, entry in enumerate(english["entries"]):
        he = hebrew.get(entry["id"])
        if he is None or (names is not None and he["name"] not in names):
            continue
        spellings = street_spellings(he, rows, register, headings)
        key = spellings_hash(spellings)
        if entry.get("spellings_hash") != key:
            todo.append((i, he, spellings, key))

    def ask(i: int, he: dict, spellings: dict) -> list[dict]:
        return respell(he, english["entries"][i], spellings) if _any(spellings) else []

    made = []
    pool = ThreadPoolExecutor(max_workers=workers)
    try:
        asked = {pool.submit(ask, i, he, spellings): (i, he, key) for i, he, spellings, key in todo}
        for done, future in enumerate(as_completed(asked), start=1):
            i, he, key = asked[future]
            changes = future.result()
            changed, unused = apply_changes(english["entries"][i], changes)
            for change in changes:
                if change in unused:
                    print(f"{he['name']}: left {change['from']} → {change['to']} out", flush=True)
                else:
                    print(f"{he['name']}: {change['from']} → {change['to']}", flush=True)
                    made.append((he["name"], change))
            english["entries"][i] = {**changed, "spellings_hash": key}
            # Write after each entry, so a failed or stopped run keeps what it has paid for.
            en_path.write_text(json.dumps(english, ensure_ascii=False, indent=2) + "\n")
            if done % 50 == 0:
                print(f"{done} of {len(todo)} entries checked", flush=True)
    finally:
        # On a failure or Ctrl-C, don't start the entries still waiting.
        pool.shutdown(cancel_futures=True)
    return made


def follow_street_titles(index_path: Path, en_path: Path) -> list[tuple[str, dict]]:
    """Spell each entry's title as its street spells it, where it's the same name.

    Claude respells only people's names, so a place's title can keep another spelling,
    such as Zikhron Ya'akov for the street Zichron Ya'akov. A title follows its street when
    both have the same words, each spelled closely, so a translated name (Hyssop for Ezov)
    or another form of a person's name (Max Bodenheimer for Dr. Bodenheimer) stays.
    Returns each change made, with the Hebrew name of its entry.
    """
    rows = json.loads(index_path.read_text())["streets"]
    english = json.loads(en_path.read_text())
    streets: dict[int, set[str]] = {}
    for r in rows:
        if r["story"] and r["name_en"]:
            streets.setdefault(r["story"], set()).add(r["name_en"])

    made = []
    for i, entry in enumerate(english["entries"]):
        names = streets.get(entry["id"], set())
        if len(names) != 1:
            continue
        (street,) = names
        title = entry["name"]
        if title == street or not _same_words(title, street):
            continue
        change = {"from": title, "to": street}
        english["entries"][i], _ = apply_changes(entry, [change])
        made.append((entry["he_name"], change))

    # Other stories that mention a respelled name follow it too. A one-word name, such as
    # Joel, can be someone else, so only longer names, and Hebrew names with Ha, spread.
    spread = [change for _, change in made if _spreads(change["from"])]
    for i, entry in enumerate(english["entries"]):
        changed, unused = apply_changes(entry, spread)
        english["entries"][i] = changed
        made += [
            (entry["he_name"], c) for c in spread if c not in unused and entry["name"] != c["to"]
        ]
    en_path.write_text(json.dumps(english, ensure_ascii=False, indent=2) + "\n")
    return made


def _same_words(title: str, street: str) -> bool:
    """Whether a title and a street name are the same words, each spelled closely.

    A street that adds Ha to a word (HaShofar for Shofar) is left out, because the title's
    word is then usually ordinary English that the text uses too.
    """
    a, b = title.split(), street.split()
    return len(a) == len(b) and all(
        _has_ha(x) == _has_ha(y) and SequenceMatcher(None, x.lower(), y.lower()).ratio() >= 0.7
        for x, y in zip(a, b, strict=True)
    )


def _spreads(name: str) -> bool:
    return len(name.split()) > 1 or _has_ha(name)


def _has_ha(word: str) -> bool:
    return re.match(r"Ha[A-Z]", word) is not None


def spellings_hash(spellings: dict) -> str:
    """A hash of everything a respelling depends on: the spellings, the prompt and the model."""
    inputs = {"spellings": spellings, "prompt": PROMPT, "model": MODEL}
    return hashlib.sha256(json.dumps(inputs, ensure_ascii=False).encode()).hexdigest()


def _is_respelling(old: str, new: str) -> bool:
    """Whether two names are close enough to be one name spelled two ways.

    Abiasaph and Aviasaf are, but Claude sometimes swaps in a different name, such as a
    mentioned street's namesake for an entry's own person, and those are far apart.
    """
    return SequenceMatcher(None, old.lower(), new.lower()).ratio() >= 0.5


def _any(spellings: dict) -> bool:
    return bool(spellings["streets"] or spellings["mentioned"])


def _hebrew_forms(row: dict, register_name: str | None, heading: str | None) -> set[str]:
    """Ways the Hebrew text might name a street: its names, and its namesake's surname."""
    forms = {row["name_osm"], register_name}
    if heading:
        forms.add(heading.split(",")[0].strip())
    # Very short forms are too often ordinary words.
    return {f for f in forms if f and len(f.replace(" ", "")) >= 4}


def _mentions(text: str, form: str) -> bool:
    return form in text and _pattern(form).search(text) is not None


@cache
def _pattern(form: str) -> re.Pattern[str]:
    return re.compile(rf"(?<!{_HEBREW_LETTER}){_PREFIX}{re.escape(form)}(?!{_HEBREW_LETTER})")
