"""Draft pointed Hebrew for the names in each story, for the list the recordings are made from.

The stories are recorded with Hebrew names and places written in pointed Hebrew, from one
list in processed/pointed-names.json (see spoken.py). This asks Claude, story by story, for
the names in the English that aren't on the list yet, with their pointed Hebrew, and adds
them, so each name is pointed once and said the same way everywhere. A person then reviews
the list in a pull request before anything is recorded.

Each story records a hash of its Hebrew and English, so a run only asks again about the
stories that have changed. A new prompt or model doesn't ask again about every story, since
that costs money: to have a run ask again about some, delete their `names_hash`.
"""

import hashlib
import json
from collections.abc import Callable
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import Any

from .spoken import is_name, is_pointed, names_in, opened_text
from .translate import MODEL

PROMPT = """\
You prepare the stories of an app about the people, places and ideas Tel Aviv's streets are \
named after, to be read aloud by an English text-to-speech voice with a British accent. The \
voice says Hebrew names badly from English letters, so Hebrew names are written in Hebrew \
letters with full vowel points (niqqud) inside the English sentence, and the voice then says \
them as an Israeli would: "She settled in רְחוֹבוֹת and worked at the כִּנֶּרֶת farm."

You get one story: the Hebrew entry it was translated from, the English as it will be read, \
and "known": names in it that already have their pointed Hebrew. Return every other name in \
the English that should be written in pointed Hebrew, with its pointed Hebrew.

Which names:
- Hebrew names of people, places, groups, books and institutions, and Hebrew words the \
English keeps as they are: Ya'akov, Kinneret, Neve Tzedek, Chovevei Tzion, HaShomer, Sefer \
HaAggadah, piyyutim, heder, Torah.
- Surnames from other languages that Israelis say their own way, for people of Jewish or \
Israeli life: Dizengoff, Lilienblum, Bialik, Feinberg, Bluwstein.
- Places in the Land of Israel and nearby, as Israelis say them: Tel Aviv, Rehovot, Rafah \
(רַפָה).
- Not names with a usual English form, which the voice already says well: Jerusalem, Jaffa, \
Jacob, Joseph, Moses, Galilee, Samaria, Egypt, Damascus, Sanhedrin, Talmud, Kabbalah. Not \
people and places abroad that aren't part of Israeli life: Odessa, Kishinev, Paris, \
Rothschild, Vespasian, General Allenby, Theodor Herzl's first name, a ship called \
Ruslan. Not Arabic names of Arab people, such as Yacoub George Hanania. Not \
English words.

How to give them:
- "english" is the name exactly as the English writes it, whole words, with its capitals \
and apostrophes: "Ne'eman", "HaShomer". A name the English writes as one phrase, such as \
"Tel Aviv", "Neve Tzedek", "Zichron Ya'akov" or "Yohanan ben Zakai", is one name. Give a \
person's first name and surname as two names, such as "Ya'akov" and "Sela", so each can be \
used in other stories, unless only the whole is a name.
- "hebrew" is the name in Hebrew letters, spelled as the Hebrew entry spells it, pointed as \
modern Israeli Hebrew says it: a vowel under every letter that has one, a dagesh in בּ כּ פּ \
where they're hard, and the dot on every ש. The points matter: without them the voice \
guesses between b and v, k and ch, p and f. Where the Hebrew entry points a name, even \
partly, follow its pointing.
- Write ג׳, ז׳ and צ׳ with the geresh mark (׳) right after the letter, before its vowel, as in \
סֶג׳ֶרָה, never with an apostrophe. Write a Hebrew acronym with gershayim (״), as in נִילִ״י. \
Join a name's words with spaces, or with a maqaf (־) where Hebrew uses one.
- Set "sure" to false for a name whose Hebrew spelling or sound you aren't sure of, such as \
a rare surname, so a person checks it.
- If there's nothing to add, return no names."""

_SCHEMA = {
    "type": "object",
    "properties": {
        "names": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "english": {"type": "string", "description": "The name as the English has it"},
                    "hebrew": {"type": "string", "description": "The name in pointed Hebrew"},
                    "sure": {"type": "boolean", "description": "Whether you're sure of it"},
                },
                "required": ["english", "hebrew", "sure"],
                "additionalProperties": False,
            },
        }
    },
    "required": ["names"],
    "additionalProperties": False,
}

type Point = Callable[[dict, str, list[str]], list[dict]]


class ClaudePointer:
    """Asks the Claude API for the pointed Hebrew of the new names in one story."""

    def __init__(self, client: Any = None) -> None:
        if client is None:
            import anthropic

            # Reads ANTHROPIC_API_KEY, or the login from `ant auth login`.
            client = anthropic.Anthropic(max_retries=6)
        self._client = client

    def __call__(self, hebrew: dict, spoken: str, known: list[str]) -> list[dict]:
        story = {
            "hebrew": {"name": hebrew["name"], "text": hebrew["text"]},
            "english": spoken,
            "known": known,
        }
        response = self._client.messages.create(
            model=MODEL,
            max_tokens=16000,
            system=PROMPT,
            messages=[{"role": "user", "content": json.dumps(story, ensure_ascii=False)}],
            output_config={
                "effort": "low",
                "format": {"type": "json_schema", "schema": _SCHEMA},
            },
        )
        if response.stop_reason != "end_turn":
            raise RuntimeError(f"Claude stopped with {response.stop_reason} on {hebrew['name']}")
        text = next(block.text for block in response.content if block.type == "text")
        return json.loads(text)["names"]


def point_names(
    guide_path: Path,
    en_path: Path,
    pointed_path: Path,
    point: Point,
    names: list[str] | None = None,
    workers: int = 1,
) -> list[tuple[str, str, bool]]:
    """Add the new names in each told story, or only the named ones, to the pointed list.

    Asks about up to `workers` stories at once, and prints each name as it's added. A name
    already on the list keeps its pointing, and so does the first pointing a run gets for a
    new one. Returns each name added, with the Hebrew name of its story and whether Claude
    was sure of it.
    """
    hebrew = {e["name"]: e for e in json.loads(guide_path.read_text())["entries"]}
    english = json.loads(en_path.read_text())
    pointed = json.loads(pointed_path.read_text())

    todo = []
    for i, entry in enumerate(english["entries"]):
        he = hebrew.get(entry["he_name"])
        # Only stories told on a street have an opening.
        if he is None or "opening" not in entry or (names is not None and he["name"] not in names):
            continue
        spoken = opened_text(entry)
        key = names_hash(he, spoken)
        if entry.get("names_hash") != key:
            todo.append((i, he, spoken, key))

    added = []
    pool = ThreadPoolExecutor(max_workers=workers)
    try:
        asked = {
            pool.submit(point, he, spoken, names_in(spoken, pointed)): (i, he, spoken, key)
            for i, he, spoken, key in todo
        }
        for done, future in enumerate(as_completed(asked), start=1):
            i, he, spoken, key = asked[future]
            for found in future.result():
                problem = _problem(found, spoken, pointed)
                if problem:
                    print(f"{he['name']}: left {found['english']} out: {problem}", flush=True)
                    continue
                pointed[found["english"]] = found["hebrew"]
                unsure = "" if found["sure"] else " (not sure)"
                print(f"{he['name']}: {found['english']} → {found['hebrew']}{unsure}", flush=True)
                added.append((he["name"], found["english"], found["sure"]))
            english["entries"][i] = {**english["entries"][i], "names_hash": key}
            # Write after each story, so a failed or stopped run keeps what it has paid for.
            pointed = dict(sorted(pointed.items(), key=lambda item: item[0].casefold()))
            pointed_path.write_text(json.dumps(pointed, ensure_ascii=False, indent=2) + "\n")
            en_path.write_text(json.dumps(english, ensure_ascii=False, indent=2) + "\n")
            if done % 50 == 0:
                print(f"{done} of {len(todo)} stories checked", flush=True)
    finally:
        # On a failure or Ctrl-C, don't start the stories still waiting.
        pool.shutdown(cancel_futures=True)
    return added


def names_hash(hebrew: dict, spoken: str) -> str:
    """A hash of what a story's names come from: its Hebrew, and its English as it's said."""
    inputs = {"hebrew": hebrew["text"], "english": spoken}
    return hashlib.sha256(json.dumps(inputs, ensure_ascii=False).encode()).hexdigest()


def _problem(found: dict, spoken: str, pointed: dict[str, str]) -> str | None:
    if found["english"] in pointed:
        return f"it's on the list already, as {pointed[found['english']] or 'English'}"
    if not is_name(found["english"]) or not names_in(spoken, [found["english"]]):
        return "the story doesn't say it"
    if not is_pointed(found["hebrew"]):
        return f"{found['hebrew']} isn't pointed Hebrew"
    return None
