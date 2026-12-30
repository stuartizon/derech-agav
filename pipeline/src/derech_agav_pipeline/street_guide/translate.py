"""Translate the street guide's entries into English with Claude, and write them as JSON.

Each translation records a hash of what it was made from: the Hebrew entry, the prompt and
the model. A run only asks Claude about entries whose hash isn't in the file yet, so after
the first run it's cheap to re-run when a few entries change.
"""

import hashlib
import json
from collections.abc import Callable
from pathlib import Path
from typing import Any

MODEL = "claude-opus-5-5"

PROMPT = """\
You translate entries from the Tel Aviv-Yafo Municipality's street guide (מדריך הרחובות) \
from Hebrew into English, for an app that tells walkers about the people, places and ideas \
Tel Aviv's streets are named after.

Translate faithfully: keep every fact, and add, drop or soften nothing. Write in clear, \
natural American English, not word for word. Keep the paragraph breaks.

- The name: give just the name people know them by, short and in the usual English order, \
such as "Theodor Herzl", "Dr. Max Nordau", "Lord Balfour" or "Edmund Allenby". Leave out \
middle names, other names, dates and centuries, and anything in brackets. For a place, event \
or idea, use its established English name if it has one, such as "Yarkon River", and \
otherwise transliterate the Hebrew as Tel Aviv's street signs do, such as "HaShifon", \
without a translation in brackets: the text says what it means.
- Names in the text: spell people and places as English writers usually do.
- Hebrew dates: translate them, and keep any Gregorian year the text gives.
- Quotations from the Bible or other sources: translate them, and keep their source.
- Leave out what only makes sense in the printed book: references to its pages, such as \
"see also page 103", and lines pointing to other entries, such as "Dizengoff, Zina – see \
Zina [Square]". Leave out asterisks, which mark words that have entries of their own.
- If the Hebrew is garbled by copying, such as jumbled punctuation or letters spaced out, \
translate what it clearly means."""

_SCHEMA = {
    "type": "object",
    "properties": {
        "name": {"type": "string", "description": "The entry's name in English"},
        "text": {"type": "string", "description": "The entry's text in English"},
    },
    "required": ["name", "text"],
    "additionalProperties": False,
}

type Translate = Callable[[dict], dict]


class ClaudeTranslator:
    """Translates one entry at a time with the Claude API."""

    def __init__(self, client: Any = None) -> None:
        if client is None:
            import anthropic

            # Reads ANTHROPIC_API_KEY, or the login from `ant auth login`.
            client = anthropic.Anthropic()
        self._client = client

    def __call__(self, entry: dict) -> dict:
        hebrew = {"name": entry["name"], "other_names": entry["other_names"], "text": entry["text"]}
        response = self._client.messages.create(
            model=MODEL,
            max_tokens=16000,
            system=PROMPT,
            messages=[{"role": "user", "content": json.dumps(hebrew, ensure_ascii=False)}],
            output_config={
                "effort": "medium",
                "format": {"type": "json_schema", "schema": _SCHEMA},
            },
        )
        if response.stop_reason != "end_turn":
            raise RuntimeError(f"Claude stopped with {response.stop_reason} on {entry['name']}")
        text = next(block.text for block in response.content if block.type == "text")
        english = json.loads(text)
        return {"name": english["name"], "text": english["text"]}


def translate_guide(
    guide_path: Path,
    out_path: Path,
    translate: Translate,
    names: list[str] | None = None,
) -> list[dict]:
    """Translate the guide's entries, or only the named ones, and write the English.

    Each translation has its entry's `id` and Hebrew heading, `he_name`. Translations already
    in the file are kept while their Hebrew entry is still in the guide unchanged, and new ones
    are added. With names, a translation whose Hebrew has changed is also kept, out of date,
    unless it's named, so a run only for some stories loses none of the others: it says which
    it kept, for a run without names to translate again. An entry translated again keeps the
    `subgroup` its story was put in by hand. Pointers to other entries have no
    text, so they're left out.
    """
    guide = json.loads(guide_path.read_text())["entries"]
    hebrew = [e for e in guide if not e["see"]]
    if names is not None:
        pointers = {e["name"]: e["see"] for e in guide if e["see"]}
        problems = [
            f"{name} only points to {pointers[name]}"
            if name in pointers
            else f"the guide has no entry named {name}"
            for name in sorted(set(names) - {e["name"] for e in hebrew})
        ]
        if problems:
            raise ValueError("; ".join(problems))

    done = {}
    by_id = {}
    if out_path.exists():
        previous = json.loads(out_path.read_text())["entries"]
        done = {e["input_hash"]: e for e in previous}
        by_id = {e["id"]: e for e in previous}

    english = []
    for entry in hebrew:
        key = input_hash(entry)
        if key not in done and (names is None or entry["name"] in names):
            done[key] = {**_subgroup(by_id.get(entry["id"])), "input_hash": key, **translate(entry)}
            # Write after each entry, so a failed run keeps what it has paid for.
            _write(out_path, english + [_story(entry, done[key])])
        if key in done:
            english.append(_story(entry, done[key]))
        elif entry["id"] in by_id:
            print(f"{entry['name']}: kept out of date, its Hebrew has changed", flush=True)
            english.append(_story(entry, by_id[entry["id"]]))

    _write(out_path, english)
    return english


def _story(entry: dict, translation: dict) -> dict:
    """A translation, with the ID and heading of the entry it translates first."""
    rest = {k: v for k, v in translation.items() if k not in ("id", "he_name", "letter")}
    return {"id": entry["id"], "he_name": entry["name"], **rest}


def _subgroup(previous: dict | None) -> dict:
    """The subgroup in an entry's [previous] translation, or nothing if it had none."""
    return {"subgroup": previous["subgroup"]} if previous and "subgroup" in previous else {}


def input_hash(entry: dict) -> str:
    """A hash of everything a translation depends on: the Hebrew, the prompt and the model."""
    inputs = {
        "name": entry["name"],
        "other_names": entry["other_names"],
        "text": entry["text"],
        "prompt": PROMPT,
        "model": MODEL,
    }
    return hashlib.sha256(json.dumps(inputs, ensure_ascii=False).encode()).hexdigest()


def _write(out_path: Path, entries: list[dict]) -> None:
    guide = {"model": MODEL, "entries": entries}
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(guide, ensure_ascii=False, indent=2) + "\n")
