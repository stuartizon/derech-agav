"""Tests for the text each story is recorded from, with Hebrew names in pointed Hebrew."""

import json
from pathlib import Path

from derech_agav_pipeline.street_guide.spoken import (
    WORD_POINTING,
    is_name,
    is_pointed,
    is_respelt,
    load_pointed_names,
    spoken_text,
)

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


def test_keeps_a_longer_name_said_in_english() -> None:
    pointed = {"Said": "סַעִיד", "Port Said": None}
    story = entry("Rabbi Said Aziri left Port Said.")
    assert spoken_text(story, pointed) == "Rabbi סַעִיד Aziri left Port Said."


def test_leaves_a_name_that_is_part_of_a_hyphenated_one() -> None:
    pointed = {"Ben": "בֶּן", "Modi": "מוֹדִי"}
    story = entry("Ben-Gurion went to Modi'in with Ben.")
    assert spoken_text(story, pointed) == "Ben-Gurion went to Modi'in with בֶּן."


def test_keeps_initials_with_a_name_said_in_english() -> None:
    pointed = {"Peretz": "פֶּרֶץ", "Y.L. Peretz": None}
    story = entry("Y.L. Peretz met Peretz.")
    assert spoken_text(story, pointed) == "Y.L. Peretz met פֶּרֶץ."
    assert is_name("Y.L. Peretz")


def test_a_name_is_not_a_possessive() -> None:
    assert is_name("Alterman")
    assert not is_name("Alterman's")


def test_finds_names_with_an_apostrophe() -> None:
    assert spoken_text(entry("Her brother Ya'akov."), POINTED) == "Her brother יַעֲקֹב."


def test_says_a_name_marked_english_in_english() -> None:
    story = entry("Allenby met Abba.")
    assert spoken_text(story, {"Allenby": None, "Abba": "אַבָּא"}) == "Allenby met אַבָּא."


def test_loads_the_list(tmp_path: Path) -> None:
    path = tmp_path / "pointed-names.json"
    path.write_text(json.dumps(POINTED, ensure_ascii=False))
    assert load_pointed_names(path) == POINTED


def test_the_list_is_kept_by_hand_in_lookup() -> None:
    assert Path(__file__).parents[2] / "data/lookup/word-pointing.json" == WORD_POINTING


def test_committed_list_is_sorted_english_to_pointed_hebrew() -> None:
    pointed = load_pointed_names(WORD_POINTING)
    assert list(pointed) == sorted(pointed, key=str.casefold)
    assert [english for english in pointed if not is_name(english)] == []
    # A name with no Hebrew (null) is said in English.
    unpointed = [
        e
        for e, he in pointed.items()
        if he is not None and not is_pointed(he) and not is_respelt(he)
    ]
    assert unpointed == []


def test_a_respelling_marks_the_stressed_vowel_with_an_accent() -> None:
    assert is_respelt("Arlózorov")
    assert not is_respelt("Arlozorov")
    assert not is_respelt("אַרְלוֹזוֹרוֹב")


def test_says_a_respelt_name_as_respelt() -> None:
    assert (
        spoken_text(entry("Arlosoroff Street."), {"Arlosoroff": "Arlózorov"}) == "Arlózorov Street."
    )


def test_a_pointed_name_has_points_on_every_word() -> None:
    assert is_pointed("תֵּל אָבִיב")
    assert is_pointed("סֶג׳ֶרָה")
    assert is_pointed("נִילִ״י")
    assert not is_pointed("תֵּל אביב")
    assert not is_pointed("Tel Aviv")
