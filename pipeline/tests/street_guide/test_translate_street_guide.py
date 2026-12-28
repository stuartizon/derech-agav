"""Tests for translating the street guide into English, with a stand-in for Claude."""

import json
from pathlib import Path
from types import SimpleNamespace

import pytest

from derech_agav_pipeline.street_guide.translate import (
    ClaudeTranslator,
    translate_guide,
)


def hebrew(id: int, name: str, text: str, see: str | None = None) -> dict:
    return {
        "id": id,
        "name": name,
        "other_names": [],
        "street_type": None,
        "born": None,
        "died": None,
        "see": see,
        "text": text,
        "letter": name[0],
        "revision": 1,
    }


NORDAU = hebrew(7, 'נורדאו, מקס, ד"ר', "סופר ועיתונאי, רופא וממנהיגי הציונות.")
LASSALLE = hebrew(5, "לסל, פרדיננד", "הוגה דעות ומנהיג סוציאליסטי גרמני־יהודי.")
POINTER = hebrew(8, "נורדאו", "", see='נורדאו, מקס, ד"ר')


class FakeTranslator:
    """Translates by tagging the Hebrew, and remembers what it was asked."""

    def __init__(self) -> None:
        self.asked: list[str] = []

    def __call__(self, entry: dict) -> dict:
        self.asked.append(entry["name"])
        return {"name": f"EN {entry['name']}", "text": f"EN {entry['text']}"}


def write_guide(path: Path, entries: list[dict]) -> Path:
    path.write_text(json.dumps({"source": "s", "credit": "c", "entries": entries}))
    return path


class TestTranslateGuide:
    def test_translates_the_named_entries(self, tmp_path: Path) -> None:
        guide = write_guide(tmp_path / "he.json", [NORDAU, LASSALLE])
        out = tmp_path / "en.json"
        translate_guide(guide, out, FakeTranslator(), names=["לסל, פרדיננד"])

        [entry] = json.loads(out.read_text())["entries"]
        assert next(iter(entry)) == "id"
        assert entry["id"] == 5
        assert entry["he_name"] == "לסל, פרדיננד"
        assert entry["name"] == "EN לסל, פרדיננד"
        assert entry["text"] == f"EN {LASSALLE['text']}"
        assert len(entry["input_hash"]) == 64

    def test_translates_every_entry_without_names(self, tmp_path: Path) -> None:
        guide = write_guide(tmp_path / "he.json", [NORDAU, LASSALLE])
        out = tmp_path / "en.json"
        translate_guide(guide, out, FakeTranslator())

        names = [e["he_name"] for e in json.loads(out.read_text())["entries"]]
        assert names == [NORDAU["name"], LASSALLE["name"]]

    def test_leaves_out_pointers(self, tmp_path: Path) -> None:
        guide = write_guide(tmp_path / "he.json", [NORDAU, POINTER])
        translator = FakeTranslator()
        translate_guide(guide, tmp_path / "en.json", translator)
        assert translator.asked == [NORDAU["name"]]

    def test_says_which_names_it_cant_find(self, tmp_path: Path) -> None:
        guide = write_guide(tmp_path / "he.json", [NORDAU])
        with pytest.raises(ValueError, match="אלנבי"):
            translate_guide(guide, tmp_path / "en.json", FakeTranslator(), names=["אלנבי"])

    def test_says_when_a_name_only_points_to_another_entry(self, tmp_path: Path) -> None:
        guide = write_guide(tmp_path / "he.json", [NORDAU, POINTER])
        with pytest.raises(ValueError, match='נורדאו only points to נורדאו, מקס, ד"ר'):
            translate_guide(guide, tmp_path / "en.json", FakeTranslator(), names=["נורדאו"])

    def test_skips_entries_already_translated(self, tmp_path: Path) -> None:
        guide = write_guide(tmp_path / "he.json", [NORDAU, LASSALLE])
        out = tmp_path / "en.json"
        translate_guide(guide, out, FakeTranslator(), names=[NORDAU["name"]])

        translator = FakeTranslator()
        translate_guide(guide, out, translator)
        assert translator.asked == [LASSALLE["name"]]
        names = [e["he_name"] for e in json.loads(out.read_text())["entries"]]
        assert names == [NORDAU["name"], LASSALLE["name"]]

    def test_translates_an_entry_again_when_its_hebrew_changes(self, tmp_path: Path) -> None:
        out = tmp_path / "en.json"
        translate_guide(write_guide(tmp_path / "he.json", [NORDAU]), out, FakeTranslator())

        edited = {**NORDAU, "text": "סופר, עיתונאי ורופא."}
        translator = FakeTranslator()
        translate_guide(write_guide(tmp_path / "he.json", [edited]), out, translator)
        assert translator.asked == [NORDAU["name"]]
        [entry] = json.loads(out.read_text())["entries"]
        assert entry["text"] == "EN סופר, עיתונאי ורופא."

    def test_a_story_translated_again_keeps_its_subgroup(self, tmp_path: Path) -> None:
        out = tmp_path / "en.json"
        translate_guide(write_guide(tmp_path / "he.json", [NORDAU]), out, FakeTranslator())
        english = json.loads(out.read_text())
        english["entries"][0]["subgroup"] = "herzls-circle"
        out.write_text(json.dumps(english))

        edited = {**NORDAU, "text": "סופר, עיתונאי ורופא."}
        translate_guide(write_guide(tmp_path / "he.json", [edited]), out, FakeTranslator())

        [entry] = json.loads(out.read_text())["entries"]
        assert entry["text"] == "EN סופר, עיתונאי ורופא."
        assert entry["subgroup"] == "herzls-circle"

    def test_keeps_an_out_of_date_translation_it_wasnt_asked_about(
        self, tmp_path: Path, capsys: pytest.CaptureFixture[str]
    ) -> None:
        out = tmp_path / "en.json"
        translate_guide(
            write_guide(tmp_path / "he.json", [NORDAU, LASSALLE]), out, FakeTranslator()
        )

        edited = {**NORDAU, "text": "סופר, עיתונאי ורופא."}
        guide = write_guide(tmp_path / "he.json", [edited, LASSALLE])
        translator = FakeTranslator()
        translate_guide(guide, out, translator, names=[LASSALLE["name"]])
        assert translator.asked == []
        entries = json.loads(out.read_text())["entries"]
        assert [e["text"] for e in entries] == [f"EN {NORDAU['text']}", f"EN {LASSALLE['text']}"]
        assert f"{NORDAU['name']}: kept out of date" in capsys.readouterr().out

        # A run without names still translates it again.
        translator = FakeTranslator()
        translate_guide(guide, out, translator)
        assert translator.asked == [NORDAU["name"]]

    def test_drops_translations_of_entries_no_longer_in_the_guide(self, tmp_path: Path) -> None:
        out = tmp_path / "en.json"
        translate_guide(
            write_guide(tmp_path / "he.json", [NORDAU, LASSALLE]), out, FakeTranslator()
        )
        translate_guide(write_guide(tmp_path / "he.json", [LASSALLE]), out, FakeTranslator())

        names = [e["he_name"] for e in json.loads(out.read_text())["entries"]]
        assert names == [LASSALLE["name"]]


class FakeMessages:
    def __init__(self, reply: str, stop_reason: str = "end_turn") -> None:
        self.reply, self.stop_reason = reply, stop_reason
        self.requests: list[dict] = []

    def create(self, **request: object) -> SimpleNamespace:
        self.requests.append(request)
        block = SimpleNamespace(type="text", text=self.reply)
        return SimpleNamespace(content=[block], stop_reason=self.stop_reason)


class TestClaudeTranslator:
    def test_sends_the_entry_and_reads_the_english(self) -> None:
        messages = FakeMessages('{"name": "Ferdinand Lassalle", "text": "Thinker."}')
        translate = ClaudeTranslator(SimpleNamespace(messages=messages))

        assert translate(LASSALLE) == {"name": "Ferdinand Lassalle", "text": "Thinker."}
        [request] = messages.requests
        prompt = json.dumps(request["messages"], ensure_ascii=False)
        assert LASSALLE["name"] in prompt and LASSALLE["text"] in prompt
        assert request["output_config"]["format"]["type"] == "json_schema"

    def test_fails_when_claude_doesn_t_finish(self) -> None:
        translate = ClaudeTranslator(SimpleNamespace(messages=FakeMessages("{", "max_tokens")))
        with pytest.raises(RuntimeError, match="max_tokens"):
            translate(LASSALLE)
