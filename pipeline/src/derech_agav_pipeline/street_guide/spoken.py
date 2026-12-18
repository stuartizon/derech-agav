"""The text each story is recorded from, with Hebrew names and places in pointed Hebrew.

An English voice reads "Rachel" as the English name and guesses at "Shabazi". Written in
Hebrew letters with vowel points, inside the English sentence, the voice says them as an
Israeli would, and the points stop it guessing between sounds such as b and v. Each name is
pointed once, in one list kept by hand (or by asking Claude), so it's said the same way in
every story and reviewed in one place. The text shown in the app keeps the English names.
"""

import json
import re
from collections.abc import Iterable, Mapping
from functools import cache
from pathlib import Path

WORD_POINTING = Path(__file__).parents[3] / "data/lookup/word-pointing.json"


def load_pointed_names(path: Path = WORD_POINTING) -> dict[str, str | None]:
    """The list of names, from the English form in the stories to its pointed Hebrew.

    A name with no Hebrew (null) is said in English, and so are the names inside it, as "Said"
    is inside "Port Said".
    """
    return json.loads(path.read_text())


def spoken_text(entry: dict, pointed: Mapping[str, str | None]) -> str:
    """The story as it's said: its opening, then its text, with names in pointed Hebrew.

    A name said in English still matches, so that "Port Said" stays whole and its "Said"
    isn't said as the Hebrew name.
    """
    return _pattern(tuple(pointed)).sub(
        lambda match: pointed[match[0]] or match[0], opened_text(entry)
    )


def opened_text(entry: dict) -> str:
    """The story as the app shows it: its opening in place of the start of the text it replaces."""
    text = entry["text"]
    opening = entry.get("opening")
    if not opening:
        return text
    rest = text.removeprefix(entry.get("replaces", "")).lstrip()
    return f"{opening} {rest}" if rest else opening


def is_name(english: str) -> bool:
    """Whether an English name can go on the list: letters, with spaces, apostrophes, hyphens
    and the full stops of initials (Y.L. Peretz).

    Not a possessive: the name without its "'s" is on the list, and the "'s" stays English.
    """
    letters = re.fullmatch(r"[A-Za-z][A-Za-z.' -]*", english) is not None
    return letters and not english.endswith("'s")


def is_pointed(hebrew: str) -> bool:
    """Whether every word of a name is Hebrew letters with vowel points."""
    return all(_HEBREW_WORD.fullmatch(w) and _POINT.search(w) for w in hebrew.split(" "))


def is_respelt(spelling: str) -> bool:
    """Whether a name is respelt in Latin letters with an accent on the stressed vowel, as in
    Arlózorov, for a name the voice stresses wrongly whatever its pointing."""
    return (
        re.fullmatch(r"[A-Za-z\u00e1\u00e9\u00ed\u00f3\u00fa' -]+", spelling) is not None
        and re.search(r"[\u00e1\u00e9\u00ed\u00f3\u00fa]", spelling) is not None
    )


def names_in(text: str, names: Iterable[str]) -> list[str]:
    """The names that the text says, as whole words."""
    return sorted(name for name in names if _pattern((name,)).search(text))


# Hebrew letters, with their vowel points and dagesh, the geresh and gershayim of names such
# as ג׳ and acronyms, and the maqaf that joins words.
_HEBREW_WORD = re.compile(r"[\u05b0-\u05c7\u05d0-\u05ea\u05be\u05f3\u05f4'\"]+")
_POINT = re.compile(r"[\u05b0-\u05bc\u05c1\u05c2\u05c7]")


@cache
def _pattern(names: tuple[str, ...]) -> re.Pattern[str]:
    # Longest first, so "Tel Aviv" is one name, not "Tel" and "Aviv". Whole words only, and not
    # part of a longer name joined by a hyphen or apostrophe, such as "Ben-Gurion" or "Modi'in",
    # but a possessive's "'s" can follow.
    alternatives = "|".join(re.escape(name) for name in sorted(names, key=len, reverse=True))
    if not names:
        return re.compile(r"(?!)")
    return re.compile(rf"(?<![\w'-])(?:{alternatives})(?!\w|-\w|'(?!s\b)\w)")
