"""Checks on the committed street index, which is edited by hand."""

import json
import re
from pathlib import Path

from derech_agav_pipeline.street_index.ids import FIRST_OWN_ID

PIPELINE = Path(__file__).parents[2]

# A number in Hebrew letters: 1 to 9, 15 and 16, or tens and units, like נ"ה, 55. Names that only
# look like one, such as נ"ס, Nahum Sokolov's initials, don't match.
NUMBER_IN_LETTERS = re.compile("""[א-ט]'|ט"[וז]|[יכלמנסעפצ]"[א-ט]""")


def rows() -> list[dict]:
    return json.loads((PIPELINE / "data/lookup/street-index.json").read_text())["streets"]


def test_no_row_is_a_draft() -> None:
    drafts = [row["name_osm"] for row in rows() if row.get("draft")]

    assert drafts == [], (
        "Check these streets' draft rows in pipeline/data/lookup/street-index.json, fix the ID, "
        'the story or the English name if they\'re wrong, and remove "draft"'
    )


def test_has_one_row_per_street_with_only_what_is_used() -> None:
    streets = rows()

    # A name has more than one row only for separate places with that name.
    assert len({(row["name_osm"], row["id"]) for row in streets}) == len(streets)
    wrong = [
        row
        for row in streets
        if set(row) - {"draft"} != {"name_osm", "id", "story", "name_en"}
        or row.get("draft", True) is not True
    ]
    assert wrong == []


def test_every_id_is_a_code_in_the_street_register_or_one_of_our_own() -> None:
    register = json.loads((PIPELINE / "data/raw/street-register.json").read_text())["rows"]
    official = {row["code"] for row in register if row["code"] == row["official_code"]}

    wrong = [row for row in rows() if row["id"] < FIRST_OWN_ID and row["id"] not in official]

    assert wrong == []


def test_every_story_is_an_entry_with_text_in_the_guide() -> None:
    guide = json.loads((PIPELINE / "data/raw/street-guide.json").read_text())["entries"]
    told = {entry["id"] for entry in guide if entry["text"]}

    wrong = [row for row in rows() if row["story"] is not None and row["story"] not in told]

    assert wrong == []


def test_a_street_numbered_in_hebrew_letters_has_no_story_or_english_name() -> None:
    wrong = [
        row
        for row in rows()
        if NUMBER_IN_LETTERS.fullmatch(row["name_osm"]) and (row["story"] or row["name_en"])
    ]

    assert wrong == []


def test_every_named_street_has_an_english_name() -> None:
    # A numbered street, like 1019 or נ"ה, needs none.
    missing = [
        row["name_osm"]
        for row in rows()
        if row["name_en"] is None
        and not row["name_osm"].isdigit()
        and not NUMBER_IN_LETTERS.fullmatch(row["name_osm"])
    ]

    assert missing == [], (
        "Give these streets an English name in pipeline/data/lookup/street-index.json"
    )


def test_english_names_follow_the_naming_rules() -> None:
    # The rules are in pipeline/README.md, under "English names".
    wrong = [
        row["name_en"]
        for row in rows()
        if row["name_en"]
        and (
            # Written in capitals, like the city's own list. Short ones, like KKL, are fine.
            any(
                len(letters) > 3 and letters.isupper()
                for letters in (
                    "".join(filter(str.isalpha, word)) for word in row["name_en"].split()
                )
            )
            # The kind of street goes unsaid, as on the map's signs: Dizengoff, not Dizengoff
            # Street.
            or any(word in {"Street", "St.", "Rehov"} for word in row["name_en"].split())
            or row["name_en"] != row["name_en"].strip()
            or "  " in row["name_en"]
        )
    ]

    assert wrong == []


def test_people_have_their_first_names_not_initials() -> None:
    titles = {"Dr.", "Prof."}

    initials = [
        row["name_en"]
        for row in rows()
        if any(word.endswith(".") and word not in titles for word in (row["name_en"] or "").split())
    ]

    assert initials == []


def test_pieces_of_one_street_have_one_english_name() -> None:
    # Rows with one ID are one street in pieces, often spelled two ways in OpenStreetMap, so
    # they take one English name. A piece of another kind, like Ussishkin Bridge or Nordau
    # Alley, says so after the name.
    kinds = {
        "Alley",
        "Boulevard",
        "Bridge",
        "Path",
        "Plaza",
        "Promenade",
        "Road",
        "Square",
        "Tunnel",
    }

    def name(row: dict) -> str | None:
        words = (row["name_en"] or "").split()
        return " ".join(words[:-1] if words and words[-1] in kinds else words) or None

    names: dict[int, set[str | None]] = {}
    for row in rows():
        names.setdefault(row["id"], set()).add(name(row))

    split = {id: sorted(n or "" for n in ids) for id, ids in names.items() if len(ids) > 1}

    assert split == {}, (
        "Give each of these streets one English name in pipeline/data/lookup/street-index.json"
    )


def test_places_with_the_same_name_tell_the_same_story_by_the_same_name() -> None:
    by_name: dict[str, set[tuple[int | None, str | None]]] = {}
    for row in rows():
        by_name.setdefault(row["name_osm"], set()).add((row["story"], row["name_en"]))

    assert {name: told for name, told in by_name.items() if len(told) > 1} == {}
