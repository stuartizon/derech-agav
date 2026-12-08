"""Write the sentence each story opens with, which says what street you're on and who or what
it's named after, and reads on into the story.

The translated guide entries start in the middle of things, often with a fragment such as
"Poet, writer and translator.", so this asks Claude for an opening sentence that names the
street, or every street, the story is told on, and takes the place of the start of the text,
keeping every word that matters from what it replaces, so the story loses nothing.
The opening and the text it replaces are kept beside the translation, not written into it, so
translating or respelling the text again doesn't lose them.

Each opening records a hash of the story's English, its streets, the prompt and the model,
so a run only asks again about stories that have changed.
"""

import hashlib
import json
import re
from collections.abc import Callable
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import Any

from .translate import MODEL

PROMPT = """\
You write the first sentence of a short story about a Tel Aviv street's name. The app reads \
it aloud to someone walking down the street, with headphones on, and shows it as the start \
of the story's text.

You get the story's title and text, translated from the Tel Aviv-Yafo Municipality's street \
guide, "streets": the English names of the streets it's told on, and "shape": how to begin.

Write one sentence that says which street this is and who or what it's named after, and \
that leads into the text, so the story reads on from it. It usually takes in the text's \
first sentence or fragment, such as "Poet, writer and translator." Then return "replaces": \
the exact start of the text that the opening takes the place of, word for word, or "" if \
the opening goes before the text as it is.

Replace only a fragment or a short sentence whose every fact the opening can carry, keeping \
its words: "Poet, writer and translator." can become "Bialik Street is named for Hayim \
Nahman Bialik, poet, writer and translator." If the first sentence is long or full of \
facts, replace nothing: write a short opening that leads into it, and leave it as it is.

- Name every street in "streets", spelled as given. A plain name can take "Street" \
("Bialik Street"). For several streets, name them all, or name one and say what the others \
are ("Nordau Boulevard, and Nordau Alley").
- Where the street's name is a Hebrew word and the title is its English meaning, give the \
meaning straight after the name, in a few words, instead of following "shape": "HaTamar \
means the date palm...", "Mazal Akrav is Hebrew for Scorpio..." \
Never put the meaning at the end ("which is what HaTamar means in Hebrew"), and never say \
"takes its name from" a word and then explain the word. Use "the" and lower case where \
English would ("the date palm").
- Begin the way "shape" says. Each story gets one of a few shapes, so that a walk's \
stories don't all begin alike. Follow it unless it really doesn't fit, and never start \
with "You're on".
- Say what a Hebrew name means once, not twice.
- If the text begins by saying what kind of street this is ("One of the streets whose \
names are connected with..."), replace nothing: name the street and what it's named for, \
and let the text go on from there.
- Don't say where streets are, or where they are from each other ("beside it", "off it"): \
you don't know.
- Don't say someone "gave" their name to a street, as if they named it themselves.
- Each description must fit what it's attached to. Where the text says "One of the \
streets named for...", that's about the street, not the person or place it's named for.
- If you replace nothing, say only the street and the name of who or what it's named for, \
with no description, since the text goes on to describe them: "Rothschild Boulevard is \
named for Baron Edmond de Rothschild." Don't sum up or hint at the story.
- The streets in "streets" are separate streets, even when their names are alike. Never \
say one is another's sign or spelling.
- Use only what the text says, and add no facts or judgments ("young", "great", \
"celebrated"). Keep any years you replace, said \
naturally ("who lived from 1870 to 1949").
- Keep it short and easy to say aloud: 25 words at most, in plain, warm American English. \
If carrying the first sentence would make it longer, or repeat itself, replace nothing.
- Use commas, not em dashes, and no interpuncts.

If you get "rejected", it's an opening you wrote for this story before, and why it didn't \
fit. Write one that fixes that."""

# The most words an opening may have, since a long one is hard to follow by ear.
MAX_WORDS = 25

# How an opening may begin. Each story gets one, picked from its name, so a walk's stories
# don't all begin alike, as they do when Claude writes each one on its own.
SHAPES = [
    'Start with the street: "Bialik Street is named for Hayim Nahman Bialik, poet..."',
    "Start with who it's named for: \"Hayim Nahman Bialik, poet..., is the namesake of Bialik "
    'Street." For a place, thing or idea, start with the street instead.'
    'Start with the street remembering: "Bialik Street remembers Hayim Nahman Bialik, poet..."',
    "Start with the walk: \"As you walk Bialik Street, you're on a street named for Hayim "
    'Nahman Bialik, poet..." For a place, thing or idea, start with the street instead.',
]

_SCHEMA = {
    "type": "object",
    "properties": {
        "opening": {"type": "string", "description": "The opening sentence"},
        "replaces": {
            "type": "string",
            "description": "The exact start of the text it replaces, or an empty string",
        },
    },
    "required": ["opening", "replaces"],
    "additionalProperties": False,
}

# The kinds of street that follow a name, which an opening may say another way.
_KINDS = {"Alley", "Boulevard", "Bridge", "Path", "Plaza", "Promenade", "Road", "Square", "Tunnel"}

type Open = Callable[[dict, list[str], dict | None], dict]


class ClaudeOpener:
    """Asks the Claude API for one story's opening."""

    def __init__(self, client: Any = None) -> None:
        if client is None:
            import anthropic

            # Reads ANTHROPIC_API_KEY, or the login from `ant auth login`.
            client = anthropic.Anthropic(max_retries=6)
        self._client = client

    def __call__(self, entry: dict, streets: list[str], rejected: dict | None = None) -> dict:
        story = {
            "name": entry["name"],
            "text": entry["text"],
            "streets": streets,
            "shape": shape_for(entry["he_name"]),
        }
        if rejected:
            # An opening it wrote before, which didn't fit, and why.
            story["rejected"] = rejected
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
            raise RuntimeError(f"Claude stopped with {response.stop_reason} on {entry['name']}")
        text = next(block.text for block in response.content if block.type == "text")
        reply = json.loads(text)
        return {"opening": reply["opening"], "replaces": reply["replaces"]}


def open_stories(
    index_path: Path,
    en_path: Path,
    opener: Open,
    names: list[str] | None = None,
    workers: int = 1,
) -> list[tuple[str, str]]:
    """Write an opening for each story told on a street, or only the named ones.

    Asks about up to `workers` stories at once, and prints each opening as it's written.
    Returns each opening written, with the Hebrew name of its entry.
    """
    rows = json.loads(index_path.read_text())["streets"]
    english = json.loads(en_path.read_text())
    streets: dict[str, set[str]] = {}
    for r in rows:
        if r["guide_entry"] and r["name_en"]:
            streets.setdefault(r["guide_entry"], set()).add(r["name_en"])

    todo = []
    for i, entry in enumerate(english["entries"]):
        told_on = sorted(streets.get(entry["he_name"], set()))
        if not told_on or (names is not None and entry["he_name"] not in names):
            continue
        key = opening_hash(entry, told_on)
        if entry.get("opening_hash") != key:
            todo.append((i, told_on, key))

    made = []
    pool = ThreadPoolExecutor(max_workers=workers)
    try:
        asked = {
            pool.submit(_ask, opener, english["entries"][i], told_on): (i, told_on, key)
            for i, told_on, key in todo
        }
        for done, future in enumerate(as_completed(asked), start=1):
            i, told_on, key = asked[future]
            entry = english["entries"][i]
            try:
                reply, problem = future.result()
            except RuntimeError as error:
                # One story Claude can't finish shouldn't stop the rest. The next run asks again.
                print(f"{entry['he_name']}: left out: {error}", flush=True)
                continue
            if problem:
                print(f"{entry['he_name']}: left out {reply['opening']!r}: {problem}", flush=True)
                continue
            print(f"{entry['he_name']}: {reply['opening']}", flush=True)
            english["entries"][i] = {
                **entry,
                "opening": reply["opening"],
                "replaces": reply["replaces"],
                "opening_hash": key,
            }
            made.append((entry["he_name"], reply["opening"]))
            # Write after each story, so a failed or stopped run keeps what it has paid for.
            en_path.write_text(json.dumps(english, ensure_ascii=False, indent=2) + "\n")
            if done % 50 == 0:
                print(f"{done} of {len(todo)} stories opened", flush=True)
    finally:
        # On a failure or Ctrl-C, don't start the stories still waiting.
        pool.shutdown(cancel_futures=True)
    return made


def _ask(opener: Open, entry: dict, streets: list[str]) -> tuple[dict, str | None]:
    """Ask for an opening, and if it doesn't fit, ask once more, saying what was wrong.

    Returns the last reply, and what's wrong with it, or None if it fits.
    """
    reply = opener(entry, streets, None)
    problem = _problem(reply, entry["text"], streets)
    if problem:
        reply = opener(entry, streets, {"opening": reply["opening"], "problem": problem})
        problem = _problem(reply, entry["text"], streets)
    return reply, problem


def shape_for(he_name: str) -> str:
    """The shape a story's opening takes, the same every time for the same story."""
    digest = hashlib.sha256(he_name.encode()).digest()
    return SHAPES[int.from_bytes(digest[:4]) % len(SHAPES)]


def opening_hash(entry: dict, streets: list[str]) -> str:
    """A hash of everything an opening depends on: the story, its streets, the prompt and the
    model."""
    inputs = {
        "name": entry["name"],
        "text": entry["text"],
        "streets": streets,
        "prompt": PROMPT,
        "shape": shape_for(entry["he_name"]),
        "model": MODEL,
    }
    return hashlib.sha256(json.dumps(inputs, ensure_ascii=False).encode()).hexdigest()


def _problem(reply: dict, text: str, streets: list[str]) -> str | None:
    """Why an opening can't be used, or None if it can."""
    if not text.startswith(reply["replaces"]):
        return f"the text doesn't start with {reply['replaces']!r}"
    if len(reply["opening"].split()) > MAX_WORDS:
        return f"it's longer than {MAX_WORDS} words: replace nothing and keep it short"
    if "—" in reply["opening"] or "·" in reply["opening"]:
        return "it has an em dash or interpunct"
    dropped = sorted(_words(reply["replaces"]) - _words(reply["opening"]))
    if dropped:
        return f"it drops {', '.join(dropped)} from what it replaces"
    missing = [s for s in streets if _without_kind(s) not in reply["opening"]]
    if missing:
        return f"it doesn't name {', '.join(missing)}"
    return None


# Words too small to carry a fact, which an opening may drop or change.
_SMALL_WORDS = {
    *("a", "an", "the", "and", "or", "of", "in", "to", "for", "on", "at", "by", "with", "as"),
    *("from", "this", "that", "these", "those", "it", "its", "is", "are", "was", "were", "be"),
    *("which", "who", "whom", "whose", "his", "her", "their", "he", "she", "they"),
}


def _words(text: str) -> set[str]:
    """The words in a text that carry its facts, lower case."""
    return {w for w in re.findall(r"[\w'’-]+", text.lower()) if w not in _SMALL_WORDS}


def _without_kind(street: str) -> str:
    words = street.split()
    return " ".join(words[:-1] if len(words) > 1 and words[-1] in _KINDS else words)
