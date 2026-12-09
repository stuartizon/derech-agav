"""Tests for drafting pointed Hebrew for the names in each story."""

import json
from pathlib import Path
from types import SimpleNamespace

import pytest

from derech_agav_pipeline.street_guide.point_names import ClaudePointer, point_names


def hebrew(name: str, text: str) -> dict:
    return {"name": name, "see": None, "text": text, "letter": name[0], "revision": 1}


def english(he_name: str, name: str, text: str, opening: str | None = None) -> dict:
    entry = {"letter": he_name[0], "he_name": he_name, "input_hash": "h", "name": name}
    entry["text"] = text
    if opening is not None:
        entry |= {"opening": opening, "replaces": "", "opening_hash": "o"}
    return entry


RACHEL = hebrew("רחל", "רחל בלובשטיין עלתה לארץ והתיישבה ברחובות.")
RACHEL_EN = english(
    "רחל",
    "Rachel",
    "Rachel Bluwstein settled in Rehovot.",
    "Rachel Street is named for a poet.",
)
SHABAZI = hebrew("שבזי, שלום", "נולד בשבז.")
SHABAZI_EN = english("שבזי, שלום", "Shalom Shabazi", "He was born in Shabaz.", "Shabazi Street.")
# An entry with no street, and so no opening, is never told.
UNTOLD = hebrew("אבוקה", "משק חקלאי.")
UNTOLD_EN = english("אבוקה", "Avuka", "An agricultural farm.")


class FakePointer:
    def __init__(self, replies: dict[str, list[dict]]) -> None:
        self.replies = replies
        self.asked: list[tuple[str, str, list[str]]] = []

    def __call__(self, hebrew: dict, spoken: str, known: list[str]) -> list[dict]:
        self.asked.append((hebrew["name"], spoken, known))
        return self.replies.get(hebrew["name"], [])


def name(english: str, hebrew: str, sure: bool = True) -> dict:
    return {"english": english, "hebrew": hebrew, "sure": sure}


def files(
    tmp_path: Path, pointed: dict[str, str | None], *pairs: tuple[dict, dict]
) -> tuple[Path, Path, Path]:
    paths = (tmp_path / "guide.json", tmp_path / "en.json", tmp_path / "pointed.json")
    paths[0].write_text(json.dumps({"entries": [he for he, _ in pairs]}, ensure_ascii=False))
    paths[1].write_text(json.dumps({"entries": [en for _, en in pairs]}, ensure_ascii=False))
    paths[2].write_text(json.dumps(pointed, ensure_ascii=False))
    return paths


def test_adds_new_names_from_each_told_story(tmp_path: Path) -> None:
    paths = files(tmp_path, {}, (RACHEL, RACHEL_EN), (UNTOLD, UNTOLD_EN))
    pointer = FakePointer(
        {"רחל": [name("Rehovot", "רְחוֹבוֹת"), name("Rachel", "רָחֵל"), name("Bluwstein", "בְּלוּבְשְׁטֵיין")]}
    )

    added = point_names(*paths, pointer)

    assert [asked for asked, _, _ in pointer.asked] == ["רחל"]
    _, spoken, _ = pointer.asked[0]
    assert spoken == "Rachel Street is named for a poet. Rachel Bluwstein settled in Rehovot."
    assert list(json.loads(paths[2].read_text()).items()) == [
        ("Bluwstein", "בְּלוּבְשְׁטֵיין"),
        ("Rachel", "רָחֵל"),
        ("Rehovot", "רְחוֹבוֹת"),
    ]
    assert sorted(english for _, english, _ in added) == ["Bluwstein", "Rachel", "Rehovot"]


def test_tells_claude_the_names_already_pointed_and_keeps_their_pointing(tmp_path: Path) -> None:
    paths = files(tmp_path, {"Rachel": "רָחֵל", "Shabaz": "שַׁבָּז"}, (RACHEL, RACHEL_EN))
    pointer = FakePointer({"רחל": [name("Rachel", "רָחֶל"), name("Rehovot", "רְחוֹבוֹת")]})

    point_names(*paths, pointer)

    assert pointer.asked[0][2] == ["Rachel"]
    pointed = json.loads(paths[2].read_text())
    assert pointed["Rachel"] == "רָחֵל"
    assert pointed["Rehovot"] == "רְחוֹבוֹת"


def test_keeps_a_name_marked_english(tmp_path: Path) -> None:
    paths = files(tmp_path, {"Rachel": None}, (RACHEL, RACHEL_EN))
    pointer = FakePointer({"רחל": [name("Rachel", "רָחֵל")]})

    point_names(*paths, pointer)

    assert pointer.asked[0][2] == ["Rachel"]
    assert json.loads(paths[2].read_text()) == {"Rachel": None}


def test_leaves_out_names_not_in_the_story_or_without_points(tmp_path: Path) -> None:
    paths = files(tmp_path, {}, (RACHEL, RACHEL_EN))
    pointer = FakePointer(
        {"רחל": [name("Rehov", "רְחוֹב"), name("Rehovot", "רחובות"), name("Rachel", "רָחֵל")]}
    )

    added = point_names(*paths, pointer)

    assert list(json.loads(paths[2].read_text())) == ["Rachel"]
    assert [english for _, english, _ in added] == ["Rachel"]


def test_first_pointing_of_a_name_wins(tmp_path: Path) -> None:
    rachel = english("רחל", "Rachel", "Born in Shabaz too.", "Rachel Street.")
    paths = files(tmp_path, {}, (SHABAZI, SHABAZI_EN), (RACHEL, rachel))
    pointer = FakePointer({"שבזי, שלום": [name("Shabaz", "שַׁבָּז")], "רחל": [name("Shabaz", "שַׁבַז")]})

    point_names(*paths, pointer)

    assert json.loads(paths[2].read_text())["Shabaz"] == "שַׁבָּז"


def test_reports_names_claude_isn_t_sure_of(tmp_path: Path) -> None:
    paths = files(tmp_path, {}, (RACHEL, RACHEL_EN))
    pointer = FakePointer({"רחל": [name("Bluwstein", "בְּלוּבְשְׁטֵיין", sure=False)]})

    added = point_names(*paths, pointer)

    assert added == [("רחל", "Bluwstein", False)]


def test_only_asks_again_about_stories_that_changed(tmp_path: Path) -> None:
    paths = files(tmp_path, {}, (RACHEL, RACHEL_EN), (SHABAZI, SHABAZI_EN))
    point_names(*paths, FakePointer({}))
    entries = json.loads(paths[1].read_text())["entries"]
    assert all("names_hash" in entry for entry in entries)

    entries[1]["text"] = "He was born in Shabaz, in Yemen."
    paths[1].write_text(json.dumps({"entries": entries}, ensure_ascii=False))
    pointer = FakePointer({})
    point_names(*paths, pointer)

    assert [asked for asked, _, _ in pointer.asked] == ["שבזי, שלום"]


def test_only_the_named_stories(tmp_path: Path) -> None:
    paths = files(tmp_path, {}, (RACHEL, RACHEL_EN), (SHABAZI, SHABAZI_EN))
    pointer = FakePointer({})

    point_names(*paths, pointer, names=["שבזי, שלום"])

    assert [asked for asked, _, _ in pointer.asked] == ["שבזי, שלום"]


class FakeMessages:
    def __init__(self, reply: str, stop_reason: str = "end_turn") -> None:
        self.reply, self.stop_reason = reply, stop_reason
        self.requests: list[dict] = []

    def create(self, **request: object) -> SimpleNamespace:
        self.requests.append(request)
        block = SimpleNamespace(type="text", text=self.reply)
        return SimpleNamespace(content=[block], stop_reason=self.stop_reason)


class TestClaudePointer:
    def test_sends_the_hebrew_the_spoken_english_and_the_known_names(self) -> None:
        reply = {"names": [name("Rehovot", "רְחוֹבוֹת")]}
        messages = FakeMessages(json.dumps(reply, ensure_ascii=False))
        pointer = ClaudePointer(SimpleNamespace(messages=messages))

        assert pointer(RACHEL, "Rachel Bluwstein settled in Rehovot.", ["Rachel"]) == [
            name("Rehovot", "רְחוֹבוֹת")
        ]
        [request] = messages.requests
        prompt = json.dumps(request["messages"], ensure_ascii=False)
        for part in (RACHEL["text"], "settled in Rehovot", "Rachel"):
            assert part in prompt
        assert request["output_config"]["format"]["type"] == "json_schema"

    def test_fails_when_claude_doesn_t_finish(self) -> None:
        pointer = ClaudePointer(SimpleNamespace(messages=FakeMessages("{", "max_tokens")))
        with pytest.raises(RuntimeError, match="max_tokens"):
            pointer(RACHEL, "Rachel.", [])
