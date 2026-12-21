"""Checks on the committed sort names, which are written by hand where the rules get one wrong."""

import json
from pathlib import Path

from derech_agav_pipeline.stories.sort_name import is_person, sort_name

PIPELINE = Path(__file__).parents[2]


def sort_names() -> dict[str, dict]:
    return json.loads((PIPELINE / "data/lookup/sort-names.json").read_text())["sort_names"]


def stories() -> list[dict]:
    return json.loads((PIPELINE / "data/processed/street-guide.en.json").read_text())["entries"]


def hebrew() -> dict[int, dict]:
    entries = json.loads((PIPELINE / "data/raw/street-guide.json").read_text())["entries"]
    return {entry["id"]: entry for entry in entries}


def test_each_sort_name_is_for_a_story_by_its_id_and_english_name() -> None:
    names = {str(story["id"]): story["name"] for story in stories()}

    wrong = [key for key, entry in sort_names().items() if names.get(key) != entry["name"]]

    assert wrong == []


def test_each_has_only_a_name_and_a_sort_name() -> None:
    wrong = [
        key
        for key, entry in sort_names().items()
        if set(entry) != {"name", "sort_name"} or not entry["sort_name"].strip()
    ]

    assert wrong == []


def test_each_differs_from_what_the_rules_give() -> None:
    entries = hebrew()

    unneeded = [
        key
        for key, entry in sort_names().items()
        if sort_name(entry["name"], person=is_person(entries[int(key)])) == entry["sort_name"]
    ]

    assert unneeded == []


def test_is_sorted_by_id() -> None:
    keys = list(sort_names())

    assert keys == sorted(keys, key=int)
