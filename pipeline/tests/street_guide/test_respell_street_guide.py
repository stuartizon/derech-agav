"""Tests for respelling the translated street guide to follow the streets' English names."""

import json
from pathlib import Path
from types import SimpleNamespace

import pytest

from derech_agav_pipeline.street_guide.respell import (
    ClaudeRespeller,
    apply_changes,
    follow_street_titles,
    respell_guide,
    street_spellings,
)

# Each story's ID, by its heading.
_IDS: dict[str, int] = {}


def story_id(heading: str) -> int:
    return _IDS.setdefault(heading, len(_IDS) + 1)


def headings() -> dict[int, str]:
    return {id: heading for heading, id in _IDS.items()}


def hebrew(name: str, text: str, see: str | None = None) -> dict:
    return {
        "id": story_id(name),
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


def english(he_name: str, name: str, text: str) -> dict:
    return {
        "id": story_id(he_name),
        "he_name": he_name,
        "input_hash": "h",
        "name": name,
        "text": text,
    }


def row(id: int, street: str, name_en: str | None, story: str | None = None) -> dict:
    """A street's row, with its story given by its heading."""
    return {
        "id": id,
        "name_osm": street,
        "story": story_id(story) if story else None,
        "name_en": name_en,
    }


AVIASAF = hebrew("אביאסף", "מבני קורח, ראו גם דיזנגוף.")
AVIASAF_EN = english("אביאסף", "Abiasaph", "One of the sons of Korah; see also Dizengof.")
DIZENGOFF = hebrew("דיזנגוף, מאיר", "ראש העירייה הראשון.")
DIZENGOFF_EN = english("דיזנגוף, מאיר", "Meir Dizengoff", "The first mayor.")
ROWS = [
    row(1, "אביאסף", "Aviasaf", "אביאסף"),
    row(404, "דיזנגוף", "Dizengoff", "דיזנגוף, מאיר"),
    row(405, "כיכר דיזנגוף", "Dizengoff Square", "דיזנגוף, מאיר"),
    row(1063, "1063", None),
    row(1110, "שד ירושלים", "Yerushalayim Boulevard"),
]
# The official names in the street register, by code.
REGISTER = {1: "אביאסף", 404: "דיזנגוף", 405: "כיכר דיזנגוף", 1110: "שדרות ירושלים"}


class TestStreetSpellings:
    def test_lists_the_streets_named_after_the_entry(self) -> None:
        spellings = street_spellings(DIZENGOFF, ROWS, REGISTER, headings())
        assert spellings["streets"] == ["Dizengoff", "Dizengoff Square"]

    def test_lists_other_streets_the_hebrew_text_mentions(self) -> None:
        spellings = street_spellings(AVIASAF, ROWS, REGISTER, headings())
        assert spellings["streets"] == ["Aviasaf"]
        assert {"hebrew": "דיזנגוף", "english": "Dizengoff"} in spellings["mentioned"]

    def test_finds_a_mention_with_a_hebrew_prefix_letter(self) -> None:
        entry = hebrew("אביאסף", "גר ברחוב, ובדיזנגוף.")
        assert {"hebrew": "דיזנגוף", "english": "Dizengoff"} in street_spellings(
            entry, ROWS, REGISTER, headings()
        )["mentioned"]

    def test_doesnt_find_a_name_inside_another_word(self) -> None:
        entry = hebrew("אביאסף", "דיזנגופים רבים.")
        assert street_spellings(entry, ROWS, REGISTER, headings())["mentioned"] == []

    def test_finds_a_mention_by_the_streets_name_in_the_register(self) -> None:
        entry = hebrew("אביאסף", "גר בשדרות ירושלים.")
        assert {"hebrew": "שדרות ירושלים", "english": "Yerushalayim Boulevard"} in street_spellings(
            entry, ROWS, REGISTER, headings()
        )["mentioned"]

    def test_leaves_out_streets_with_no_english_name(self) -> None:
        entry = hebrew("אביאסף", "ליד 1063.")
        assert street_spellings(entry, ROWS, REGISTER, headings())["mentioned"] == []


class TestApplyChanges:
    def test_replaces_every_whole_word_in_the_name_and_text(self) -> None:
        entry = english("אביאסף", "Abiasaph", "Abiasaph's father; Abiasaph again; Abiasaphite.")
        changed, unused = apply_changes(entry, [{"from": "Abiasaph", "to": "Aviasaf"}])
        assert changed["name"] == "Aviasaf"
        assert changed["text"] == "Aviasaf's father; Aviasaf again; Abiasaphite."
        assert unused == []

    def test_reports_changes_whose_text_isnt_there(self) -> None:
        _, unused = apply_changes(AVIASAF_EN, [{"from": "Nowhere", "to": "Somewhere"}])
        assert unused == [{"from": "Nowhere", "to": "Somewhere"}]

    def test_turns_down_changes_that_arent_respellings(self) -> None:
        entry = english("יעקב", "Yaakov Steinberg", "Yaakov Steinberg, poet.")
        changes = [{"from": "Steinberg", "to": "Zerubavel"}, {"from": "Yaakov", "to": "Ya'akov"}]
        changed, unused = apply_changes(entry, changes)
        assert changed["name"] == "Ya'akov Steinberg"
        assert unused == [{"from": "Steinberg", "to": "Zerubavel"}]


class FakeRespeller:
    """Changes what it's told to, and remembers which entries it was asked about."""

    def __init__(self, changes: dict[str, list[dict]] | None = None) -> None:
        self.changes = changes or {}
        self.asked: list[tuple[str, dict]] = []

    def __call__(self, hebrew: dict, english: dict, spellings: dict) -> list[dict]:
        self.asked.append((hebrew["name"], spellings))
        return self.changes.get(hebrew["name"], [])


def write_files(
    tmp_path: Path, guide: list[dict], en: list[dict], rows: list[dict]
) -> tuple[Path, Path, Path, Path]:
    guide_path = tmp_path / "he.json"
    guide_path.write_text(json.dumps({"source": "s", "credit": "c", "entries": guide}))
    index_path = tmp_path / "index.json"
    index_path.write_text(json.dumps({"streets": rows}))
    register_path = tmp_path / "register.json"
    register = [{"code": c, "official_code": c, "name": n} for c, n in REGISTER.items()]
    register_path.write_text(json.dumps({"source": "s", "rows": register}))
    en_path = tmp_path / "en.json"
    en_path.write_text(json.dumps({"model": "m", "entries": en}))
    return guide_path, index_path, register_path, en_path


class TestRespellGuide:
    def test_respells_entries_and_writes_them(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [AVIASAF, DIZENGOFF], [AVIASAF_EN, DIZENGOFF_EN], ROWS)
        respell = FakeRespeller(
            {
                "אביאסף": [
                    {"from": "Abiasaph", "to": "Aviasaf"},
                    {"from": "Dizengof", "to": "Dizengoff"},
                ]
            }
        )
        changes = respell_guide(*paths, respell)

        aviasaf, dizengoff = json.loads(paths[3].read_text())["entries"]
        assert aviasaf["name"] == "Aviasaf"
        assert aviasaf["text"] == "One of the sons of Korah; see also Dizengoff."
        assert dizengoff["text"] == DIZENGOFF_EN["text"]
        assert len(aviasaf["spellings_hash"]) == 64
        assert changes == [
            ("אביאסף", {"from": "Abiasaph", "to": "Aviasaf"}),
            ("אביאסף", {"from": "Dizengof", "to": "Dizengoff"}),
        ]

    def test_tells_claude_the_street_spellings(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [AVIASAF], [AVIASAF_EN], ROWS)
        respell = FakeRespeller()
        respell_guide(*paths, respell)
        [(name, spellings)] = respell.asked
        assert name == "אביאסף"
        # Only Aviasaf is in this guide, so no other story's heading gives a surname to look for.
        assert spellings == street_spellings(AVIASAF, ROWS, REGISTER, {AVIASAF["id"]: "אביאסף"})

    def test_skips_entries_already_respelled_with_the_same_spellings(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [AVIASAF, DIZENGOFF], [AVIASAF_EN, DIZENGOFF_EN], ROWS)
        respell_guide(*paths, FakeRespeller())

        respell = FakeRespeller()
        respell_guide(*paths, respell)
        assert respell.asked == []

    def test_respells_again_when_a_street_name_changes(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [AVIASAF, DIZENGOFF], [AVIASAF_EN, DIZENGOFF_EN], ROWS)
        respell_guide(*paths, FakeRespeller())

        renamed = [row(1, "אביאסף", "Avi'asaf", "אביאסף"), *ROWS[1:]]
        paths[1].write_text(json.dumps({"streets": renamed}))
        respell = FakeRespeller()
        respell_guide(*paths, respell)
        assert [name for name, _ in respell.asked] == ["אביאסף"]

    def test_respells_only_the_named_entries(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [AVIASAF, DIZENGOFF], [AVIASAF_EN, DIZENGOFF_EN], ROWS)
        respell = FakeRespeller()
        respell_guide(*paths, respell, names=["דיזנגוף, מאיר"])
        assert [name for name, _ in respell.asked] == ["דיזנגוף, מאיר"]

    def test_skips_entries_with_no_street_spellings(self, tmp_path: Path) -> None:
        lonely = hebrew("אחר", "טקסט.")
        paths = write_files(tmp_path, [lonely], [english("אחר", "Other", "Text.")], ROWS)
        respell = FakeRespeller()
        respell_guide(*paths, respell)
        assert respell.asked == []
        [entry] = json.loads(paths[3].read_text())["entries"]
        assert len(entry["spellings_hash"]) == 64

    def test_asks_about_several_entries_at_once(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [AVIASAF, DIZENGOFF], [AVIASAF_EN, DIZENGOFF_EN], ROWS)
        respell = FakeRespeller({"אביאסף": [{"from": "Abiasaph", "to": "Aviasaf"}]})
        changes = respell_guide(*paths, respell, workers=4)

        assert sorted(name for name, _ in respell.asked) == ["אביאסף", "דיזנגוף, מאיר"]
        assert changes == [("אביאסף", {"from": "Abiasaph", "to": "Aviasaf"})]
        aviasaf, dizengoff = json.loads(paths[3].read_text())["entries"]
        assert aviasaf["name"] == "Aviasaf"
        assert "spellings_hash" in dizengoff


class FakeMessages:
    def __init__(self, reply: str, stop_reason: str = "end_turn") -> None:
        self.reply, self.stop_reason = reply, stop_reason
        self.requests: list[dict] = []

    def create(self, **request: object) -> SimpleNamespace:
        self.requests.append(request)
        block = SimpleNamespace(type="text", text=self.reply)
        return SimpleNamespace(content=[block], stop_reason=self.stop_reason)


class TestClaudeRespeller:
    def test_sends_both_languages_and_the_spellings_and_reads_the_changes(self) -> None:
        messages = FakeMessages('{"changes": [{"from": "Abiasaph", "to": "Aviasaf"}]}')
        respell = ClaudeRespeller(SimpleNamespace(messages=messages))
        spellings = street_spellings(AVIASAF, ROWS, REGISTER, headings())

        assert respell(AVIASAF, AVIASAF_EN, spellings) == [{"from": "Abiasaph", "to": "Aviasaf"}]
        [request] = messages.requests
        prompt = json.dumps(request["messages"], ensure_ascii=False)
        for part in (AVIASAF["text"], AVIASAF_EN["text"], "Aviasaf", "Dizengoff"):
            assert part in prompt
        assert request["output_config"]["format"]["type"] == "json_schema"

    def test_fails_when_claude_doesn_t_finish(self) -> None:
        respell = ClaudeRespeller(SimpleNamespace(messages=FakeMessages("{", "max_tokens")))
        with pytest.raises(RuntimeError, match="max_tokens"):
            respell(AVIASAF, AVIASAF_EN, street_spellings(AVIASAF, ROWS, REGISTER, headings()))


def test_titles_follow_their_street_when_spelled_another_way(tmp_path: Path) -> None:
    en_path = tmp_path / "en.json"
    index_path = tmp_path / "index.json"
    zichron = english("זכרון יעקב", "Zikhron Ya'akov", "Zikhron Ya'akov was founded in 1882.")
    index_path.write_text(
        json.dumps(
            {
                "streets": [
                    row(101, "זכרון יעקב", "Zichron Ya'akov", "זכרון יעקב"),
                    row(102, "אזוב", "Ezov", "אזוב"),
                    row(103, "השופר", "HaShofar", "השופר"),
                    row(104, "מור", "Mor", "מור"),
                    row(105, "בודנהיימר", "Dr. Bodenheimer", "בודנהיימר"),
                    row(106, "כיכר דיזנגוף", "Dizengoff Square", "דיזנגוף, מאיר"),
                ]
            }
        )
    )
    en_path.write_text(
        json.dumps(
            {
                "entries": [
                    zichron,
                    english("אזוב", "Hyssop", "A plant."),
                    english("השופר", "Shofar", "The Shofar is blown."),
                    english("מור", "Myrrh", "A resin."),
                    english("בודנהיימר", "Max Bodenheimer", "A Zionist."),
                    DIZENGOFF_EN,
                ]
            }
        )
    )

    made = follow_street_titles(index_path, en_path)

    entries = json.loads(en_path.read_text())["entries"]
    assert entries[0]["name"] == "Zichron Ya'akov"
    assert entries[0]["text"] == "Zichron Ya'akov was founded in 1882."
    # Translated names, a word the street adds Ha to, another form of a person's name, and
    # a street with fewer words than the title stay as they are.
    assert [e["name"] for e in entries[1:]] == [
        "Hyssop",
        "Shofar",
        "Myrrh",
        "Max Bodenheimer",
        "Meir Dizengoff",
    ]
    assert made == [("זכרון יעקב", {"from": "Zikhron Ya'akov", "to": "Zichron Ya'akov"})]


def test_other_stories_follow_a_respelled_title_of_more_than_one_word(tmp_path: Path) -> None:
    en_path = tmp_path / "en.json"
    index_path = tmp_path / "index.json"
    index_path.write_text(
        json.dumps(
            {
                "streets": [
                    row(107, "זכרון יעקב", "Zichron Ya'akov", "זכרון יעקב"),
                    row(108, "יואל", "Yoel", "יואל"),
                    row(109, "התחיה", "HaTechiya", "התחייה"),
                ]
            }
        )
    )
    en_path.write_text(
        json.dumps(
            {
                "entries": [
                    english("זכרון יעקב", "Zikhron Ya'akov", "A town."),
                    english("יואל", "Joel", "A prophet."),
                    english("התחייה", "HaTehiya", "Revival."),
                    english("אהרונסון", "Aaron Aaronsohn", "Born in Zikhron Ya'akov, like Joel."),
                    english("התקומה", "HaTkuma", "Like HaTehiya nearby."),
                ]
            }
        )
    )

    made = follow_street_titles(index_path, en_path)

    entries = json.loads(en_path.read_text())["entries"]
    # A one-word name such as Joel can be someone else, so only longer names, and Hebrew
    # names starting with Ha, spread.
    assert entries[3]["text"] == "Born in Zichron Ya'akov, like Joel."
    assert entries[4]["text"] == "Like HaTechiya nearby."
    assert ("אהרונסון", {"from": "Zikhron Ya'akov", "to": "Zichron Ya'akov"}) in made
