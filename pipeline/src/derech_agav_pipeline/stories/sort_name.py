"""The name each story is sorted by in My Tel Aviv, so the stories read in alphabetical order.

People with a surname are sorted by it ("Dizengoff, Meir"). People known by their given name, such
as "Immanuel of Rome", "Klonimus ben Klonimus" or "Yehuda HaLevi", are sorted by it, and so is
everything else: places, months and words. Titles such as Rabbi, Dr. and King, and a leading
"The", are left out. A short list written by hand, data/lookup/sort-names.json, gives the names
these rules get wrong.
"""

import re

TITLES = (
    "Chief Inspector",
    "Rabbi",
    "Rabbenu",
    "Rabban",
    "Rav",
    "Dr.",
    "Prof.",
    "Lord",
    "Baron",
    "Sir",
    "King",
    "Queen",
    "General",
    "Judge",
    "Justice",
    "Don",
    "The",
)

# Words that make a name a given name with something after it: "son of", "of Place", "the Elder",
# a Hebrew word joined to ha (the), he or me (from), a Gaon, or a king's number.
GIVEN_NAME = re.compile(
    r"\b(ben|bar|bat|ibn|son|of|the)\b|\b(Ha|He|Me|Mi)[A-Z]|\bGaon\b|^Ibn\b|\b[IVX]+$"
)

# Capitalized words that are the first part of a surname: Ben Gurion, Bar Ilan, Even Shoshan,
# La Guardia.
SURNAME_STARTS = {
    "Ben",
    "Bar",
    "Bat",
    "Bet",
    "Even",
    "El",
    "Da",
    "De",
    "Di",
    "Du",
    "La",
    "Le",
    "Van",
    "Von",
}

# Small words before a surname, which go after the given name: "Rothschild, Edmond de".
PARTICLES = {"de", "da", "di", "du", "del", "della", "van", "von", "der", "le", "la"}


def is_person(hebrew: dict) -> bool:
    """Whether the guide's Hebrew entry is a person with a surname: it has dates or a comma."""
    return bool(hebrew.get("born") or hebrew.get("died") or "," in hebrew["name"])


def sort_name(name: str, person: bool) -> str:
    """The name to sort the story called [name] by, if it's about a [person] with a surname."""
    bare = _without_titles(name)
    if not person:
        return bare
    bare = bare.split(",")[0].strip()
    words = bare.split()
    if len(words) == 1 or GIVEN_NAME.search(bare):
        return bare
    start = len(words) - 1
    while start > 1 and words[start - 1] in SURNAME_STARTS:
        start -= 1
    given = words[:start]
    particles = []
    while len(given) > 1 and given[-1] in PARTICLES:
        particles.insert(0, given.pop())
    return f"{' '.join(words[start:])}, {' '.join(given + particles)}"


def _without_titles(name: str) -> str:
    """The name without the titles it starts with, unless a title is all it is.

    A title followed by a Hebrew word joined to ha, or by a small word, is part of a name: Rav
    HaChovel is a ship's captain, and the Rabbi of Bacharach is known by his title.
    """
    while True:
        for title in TITLES:
            rest = name.removeprefix(title + " ")
            if rest != name and re.match(r"[A-Z]", rest) and not re.match(r"(Ha|He)[A-Z]", rest):
                name = rest
                break
        else:
            return name
