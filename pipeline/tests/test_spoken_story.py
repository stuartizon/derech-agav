"""Tests for the text each story is recorded from, with Hebrew names in pointed Hebrew."""

import json
import re
from pathlib import Path

from derech_agav_pipeline.street_guide.spoken import POINTED_NAMES, load_pointed_names, spoken_text

POINTED = {
    "Tel Aviv": "תֵּל אָבִיב",
    "Aviv": "אָבִיב",
    "Abba": "אַבָּא",
    "Dizengoff": "דִּיזֶנְגּוֹף",
    "Ya'akov": "יַעֲקֹב",
}


def entry(text: str, opening: str = "", replaces: str = "") -> dict:
    return {"name": "Story", "text": text, "opening": opening, "replaces": replaces}


def test_says_the_opening_in_place_of_what_it_replaces() -> None:
    story = entry("Poet. Born in Russia.", "Rachel Street is named for a poet.", "Poet.")
    assert spoken_text(story, {}) == "Rachel Street is named for a poet. Born in Russia."


def test_says_an_opening_that_replaces_nothing_before_the_text() -> None:
    story = entry("Born in Russia.", "Rachel Street is named for a poet.")
    assert spoken_text(story, {}) == "Rachel Street is named for a poet. Born in Russia."


def test_says_the_text_alone_when_there_is_no_opening() -> None:
    assert spoken_text(entry("Born in Russia."), {}) == "Born in Russia."


def test_writes_names_in_pointed_hebrew() -> None:
    story = entry("Abba moved to Tel Aviv.")
    assert spoken_text(story, POINTED) == "אַבָּא moved to תֵּל אָבִיב."


def test_prefers_the_longest_name() -> None:
    assert spoken_text(entry("Tel Aviv, or Aviv."), POINTED) == "תֵּל אָבִיב, or אָבִיב."


def test_changes_only_whole_words() -> None:
    story = entry("Abbas met Abba at Dizengoffs.")
    assert spoken_text(story, POINTED) == "Abbas met אַבָּא at Dizengoffs."


def test_keeps_a_possessive() -> None:
    story = entry("Dizengoff's house and Ya'akov's.")
    assert spoken_text(story, POINTED) == "דִּיזֶנְגּוֹף's house and יַעֲקֹב's."


def test_finds_names_with_an_apostrophe() -> None:
    assert spoken_text(entry("Her brother Ya'akov."), POINTED) == "Her brother יַעֲקֹב."


def test_loads_the_list(tmp_path: Path) -> None:
    path = tmp_path / "pointed-names.json"
    path.write_text(json.dumps(POINTED, ensure_ascii=False))
    assert load_pointed_names(path) == POINTED


# Hebrew letters, and the vowel points and dagesh that go on them.
_HEBREW_WORD = re.compile(r"[ְ-ׇא-ת'\"״׳־]+")
_POINT = re.compile(r"[ְ-ׇּׁׂ]")


def test_committed_list_is_sorted_english_to_pointed_hebrew() -> None:
    pointed = load_pointed_names(POINTED_NAMES)
    assert list(pointed) == sorted(pointed, key=str.casefold)
    for english, hebrew in pointed.items():
        assert re.fullmatch(r"[A-Za-z][A-Za-z' -]*", english), english
        words = hebrew.split(" ")
        assert all(_HEBREW_WORD.fullmatch(word) for word in words), (english, hebrew)
        assert all(_POINT.search(word) for word in words), f"{english}: {hebrew} needs points"
