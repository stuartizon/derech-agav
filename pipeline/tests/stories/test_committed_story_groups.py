"""Checks on the committed story groups, which are kept by hand."""

import json
import re
from collections import Counter
from pathlib import Path

PIPELINE = Path(__file__).parents[2]


def read(path: str) -> dict:
    return json.loads((PIPELINE / path).read_text())


def groups() -> list[dict]:
    return read("data/lookup/story-groups.json")["groups"]


def grouped() -> list[tuple[str, str]]:
    """Every story in the groups, by ID and English name."""
    return [
        story
        for group in groups()
        for subgroup in group["subgroups"]
        for story in subgroup["stories"].items()
    ]


def test_every_story_the_app_plays_is_in_a_group() -> None:
    recorded = set(read("data/processed/recordings.json")["recordings"])
    told = {str(row["story"]) for row in read("data/lookup/street-index.json")["streets"]}

    missing = (recorded & told) - {key for key, _ in grouped()}

    assert sorted(missing, key=int) == []


def test_no_story_is_in_two_subgroups() -> None:
    times = Counter(key for key, _ in grouped())

    assert [key for key, count in times.items() if count > 1] == []


def test_each_story_is_listed_by_its_id_and_english_name() -> None:
    entries = read("data/processed/street-guide.en.json")["entries"]
    names = {str(entry["id"]): entry["name"] for entry in entries}

    assert [story for story in grouped() if names.get(story[0]) != story[1]] == []


def test_stories_are_sorted_by_id() -> None:
    for group in groups():
        for subgroup in group["subgroups"]:
            keys = list(subgroup["stories"])
            assert keys == sorted(keys, key=int), subgroup["name"]


def test_each_group_has_its_own_color() -> None:
    colors = [group["color"] for group in groups()]

    assert all(re.fullmatch("#[0-9A-F]{6}", color) for color in colors)
    assert len(set(colors)) == len(colors)


def test_each_cover_is_one_of_the_groups_stories_with_an_image() -> None:
    images = read("data/lookup/images.json")["images"]

    for group in groups():
        cover = str(group["cover"])
        assert any(cover in subgroup["stories"] for subgroup in group["subgroups"]), group["name"]
        assert cover in images, group["name"]
