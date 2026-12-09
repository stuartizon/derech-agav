"""The text each story is recorded from, with Hebrew names and places in pointed Hebrew.

An English voice reads "Rachel" as the English name and guesses at "Shabazi". Written in
Hebrew letters with vowel points, inside the English sentence, the voice says them as an
Israeli would, and the points stop it guessing between sounds such as b and v. Each name is
pointed once, in one committed list, so it's said the same way in every story and reviewed
in one place. The text shown in the app keeps the English names.
"""

import json
import re
from functools import cache
from pathlib import Path

POINTED_NAMES = Path(__file__).parents[3] / "processed/pointed-names.json"


def load_pointed_names(path: Path = POINTED_NAMES) -> dict[str, str]:
    """The list of names, from the English form in the stories to its pointed Hebrew."""
    return json.loads(path.read_text())


def spoken_text(entry: dict, pointed: dict[str, str]) -> str:
    """The story as it's said: its opening, then its text, with names in pointed Hebrew."""
    return _pattern(tuple(pointed)).sub(lambda match: pointed[match[0]], _opened_text(entry))


def _opened_text(entry: dict) -> str:
    # The same as the app shows: the opening in place of the start of the text it replaces.
    text = entry["text"]
    opening = entry.get("opening")
    if not opening:
        return text
    rest = text.removeprefix(entry.get("replaces", "")).lstrip()
    return f"{opening} {rest}" if rest else opening


@cache
def _pattern(names: tuple[str, ...]) -> re.Pattern[str]:
    # Longest first, so "Tel Aviv" is one name, not "Tel" and "Aviv". Whole words only, but a
    # possessive's "'s" can follow.
    alternatives = "|".join(re.escape(name) for name in sorted(names, key=len, reverse=True))
    return re.compile(rf"(?<![\w'])(?:{alternatives})(?!\w)" if names else r"(?!)")
