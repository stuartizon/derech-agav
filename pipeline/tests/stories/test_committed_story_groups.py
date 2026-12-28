"""Checks on the committed story groups, and the subgroup each story is in, both kept by hand."""

import json
import re
from pathlib import Path

PIPELINE = Path(__file__).parents[2]


def read(path: str) -> dict:
    return json.loads((PIPELINE / path).read_text())


def groups() -> list[dict]:
    return read("data/lookup/story-groups.json")["groups"]


def subgroups() -> dict[int, str]:
    """The subgroup of each story that has one, by the story's ID."""
    entries = read("data/processed/street-guide.en.json")["entries"]
    return {entry["id"]: entry["subgroup"] for entry in entries if "subgroup" in entry}


def test_every_story_the_app_plays_has_a_subgroup() -> None:
    recorded = {int(key) for key in read("data/processed/recordings.json")["recordings"]}
    told = {row["story"] for row in read("data/lookup/street-index.json")["streets"]}

    assert sorted((recorded & told) - set(subgroups())) == []


def test_every_subgroup_has_a_story_and_every_storys_subgroup_exists() -> None:
    listed = {subgroup["id"] for group in groups() for subgroup in group["subgroups"]}

    assert set(subgroups().values()) == listed


def test_no_two_groups_or_subgroups_share_an_id() -> None:
    for ids in (
        [group["id"] for group in groups()],
        [subgroup["id"] for group in groups() for subgroup in group["subgroups"]],
    ):
        assert len(set(ids)) == len(ids)


def test_each_group_has_its_own_color() -> None:
    colors = [group["color"] for group in groups()]

    assert all(re.fullmatch("#[0-9A-F]{6}", color) for color in colors)
    assert len(set(colors)) == len(colors)


def test_each_cover_is_one_of_the_groups_stories_with_an_image() -> None:
    images = read("data/lookup/images.json")["images"]
    in_subgroup = subgroups()

    for group in groups():
        assert in_subgroup[group["cover"]] in {s["id"] for s in group["subgroups"]}, group["name"]
        assert str(group["cover"]) in images, group["name"]
