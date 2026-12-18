"""Match the street guide's entries to the street shapes, by Hebrew name.

The street shapes come from OpenStreetMap and the guide from the municipality, and they
write the same name differently: "שדרות רוטשילד" in one is "רוטשילד, בנימין אדמונד דה,
הברון" in the other. So names are compared as sets of words, with spelling marks,
punctuation, street types and titles set aside. A street matches an entry when:

1. their words are the same ("same name"), or else
2. only one entry is similar: its words, or one of its other names', are the same when
   spelled without ו and י, or the street's words are some of the entry's, as in "ריינס"
   and "ריינס, יצחק יעקב" ("similar name").

Anything else is left for a person (or Claude) to check by hand.
"""

import re
import unicodedata
from typing import NamedTuple

# Hebrew points and cantillation marks, as in "אַבּוּדַרהם".
_POINTS = re.compile("[֑-ׇ]")
# What separates words in a name, besides spaces. Quotes stay, inside a word, since they mark
# an abbreviation like ד"ר or ז'בוטינסקי.
_SEPARATORS = re.compile(r"[\s,.;:()\[\]\-–—־/]+")

# Words that say what kind of street it is, often abbreviated: "שד'" is "שדרות".
STREET_TYPES = frozenset(
    {
        "רחוב",
        "רח",
        "שדרות",
        "שדרה",
        "שדרת",
        "שד",
        "סמטת",
        "סמטה",
        "סמ",
        "כיכר",
        "ככר",
        "שביל",
        "דרך",
        "מבוא",
        "משעול",
        "נתיב",
        "רציף",
        "כביש",
        "טיילת",
    }
)

# Titles that one source gives a person and the other often doesn't.
TITLES = frozenset(
    {
        "הרב",
        "רב",
        "רבי",
        "ר",
        "דר",
        'ד"ר',
        "פרופ",
        "פרופסור",
        "השופט",
        "המלך",
        "הברון",
        'האדמו"ר',
        "רבנו",
        "רבינו",
        "לורד",
        "סר",
        "אלוף",
        "האלוף",
    }
)


def words(name: str) -> frozenset[str]:
    """The words of a name that say who or what it is, without street types or titles."""
    name = _POINTS.sub("", unicodedata.normalize("NFC", name))
    # Hebrew geresh and gershayim, and other apostrophes, as ASCII quotes.
    name = name.translate(str.maketrans({"׳": "'", "״": '"', "`": "'", "’": "'", "“": '"'}))
    every = {word.strip("'\"") for word in _SEPARATORS.split(name)} - {""}
    # A name that is only a title or a street type, like "אלוף", keeps it.
    return frozenset(every - STREET_TYPES - TITLES or every)


def _plain(word: str) -> str:
    """A word spelled without ו and י after its first letter, as either source may spell it."""
    return word[0] + re.sub("[וי]", "", word[1:])


def _plain_words(name: str) -> frozenset[str]:
    return frozenset(_plain(word) for word in words(name))


def match_streets(streets: list[str], entries: list[dict]) -> list[dict]:
    """Match each street to an entry.

    Returns one row per street, in the order given: the street, the ID of its entry, its
    `story`, or None, and how it matched: "same name", "similar name" or "none".
    """
    # The IDs of entries with a story, by heading. A heading two entries share can't say
    # which is meant.
    told: dict[str, list[int]] = {}
    for entry in entries:
        if entry["text"]:
            told.setdefault(entry["name"], []).append(entry["id"])
    unique = {name: ids[0] for name, ids in told.items() if len(ids) == 1}

    # Every name an entry goes by, with the story it leads to. A pointer leads to the entry
    # it points to.
    names: list[_Name] = []
    for entry in entries:
        story = unique.get(entry["name"] if entry["text"] else entry["see"])
        if story is not None:
            names.append(_Name(words(entry["name"]), _plain_words(entry["name"]), story, True))
            # The guide's other names are less sure: some are notes, like "רחוב אלנבי".
            for name in entry["other_names"]:
                if not name.startswith("רחוב"):
                    names.append(_Name(words(name), _plain_words(name), story, False))

    rows = []
    for street in streets:
        story, how = _match(street, names)
        rows.append({"street": street, "story": story, "match": how})
    return rows


class _Name(NamedTuple):
    """A name an entry goes by, as words, and the ID of the story it leads to."""

    words: frozenset[str]
    plain_words: frozenset[str]
    story: int
    main: bool


def _match(street: str, names: list[_Name]) -> tuple[int | None, str]:
    street_words = words(street)
    if not street_words:
        return None, "none"
    same = {name.story for name in names if name.main and name.words == street_words}
    if len(same) == 1:
        return same.pop(), "same name"
    if same:
        return None, "none"

    plain = _plain_words(street)
    similar = {
        name.story
        for name in names
        if name.plain_words == plain
        or name.main
        and (street_words <= name.words or plain <= name.plain_words)
    }
    if len(similar) == 1:
        return similar.pop(), "similar name"
    return None, "none"
