"""Tests for writing each story's opening sentence."""

import json
from pathlib import Path
from types import SimpleNamespace

import pytest

from derech_agav_pipeline.street_guide import opening
from derech_agav_pipeline.street_guide.opening import SHAPES, ClaudeOpener, open_stories, shape_for

# Each story's ID, by its heading.
_IDS: dict[str, int] = {}


def story_id(heading: str) -> int:
    return _IDS.setdefault(heading, len(_IDS) + 1)


def english(he_name: str, name: str, text: str) -> dict:
    return {
        "id": story_id(he_name),
        "he_name": he_name,
        "input_hash": "h",
        "name": name,
        "text": text,
    }


def row(street: str, name_en: str | None, story: str | None) -> dict:
    """A street's row, with its story given by its heading."""
    return {"name_osm": street, "name_en": name_en, "story": story_id(story) if story else None}


BIALIK = english(
    "ביאליק, חיים נחמן", "Hayim Nahman Bialik", "Poet and translator. Born in Ukraine."
)
SHABAZI = english("שבזי, שלום", "Shalom Shabazi", "Poet of Yemenite Jewry. Born in Najd.")
UNTOLD = english("אבוקה", "Avuka", "An agricultural farm.")
ROWS = [
    row("ביאליק", "Bialik", "ביאליק, חיים נחמן"),
    row("שבזי", "Shabazi", "שבזי, שלום"),
    row("סמטת שבזי", "Shabazi Alley", "שבזי, שלום"),
    row("1063", None, None),
]

BIALIK_OPENING = {
    "opening": "Bialik Street is named for Hayim Nahman Bialik, poet and translator.",
    "replaces": "Poet and translator.",
}


class FakeOpener:
    """Answers with each story's replies in turn, the last one again once they run out."""

    def __init__(self, replies: dict[str, dict | list[dict]] | None = None) -> None:
        self.replies = {k: v if isinstance(v, list) else [v] for k, v in (replies or {}).items()}
        self.asked: list[tuple[str, list[str]]] = []
        self.told: list[dict | None] = []

    def __call__(self, entry: dict, streets: list[str], rejected: dict | None = None) -> dict:
        self.asked.append((entry["he_name"], streets))
        self.told.append(rejected)
        default = {"opening": " and ".join(streets) + ".", "replaces": ""}
        replies = self.replies.get(entry["he_name"], [default])
        return replies[min(len(self.told) - 1, len(replies) - 1)]


def write_files(tmp_path: Path, entries: list[dict], rows: list[dict]) -> tuple[Path, Path]:
    index_path = tmp_path / "index.json"
    index_path.write_text(json.dumps({"streets": rows}))
    en_path = tmp_path / "en.json"
    en_path.write_text(json.dumps({"model": "m", "entries": entries}))
    return index_path, en_path


def entries(en_path: Path) -> dict[str, dict]:
    return {e["he_name"]: e for e in json.loads(en_path.read_text())["entries"]}


class TestOpenStories:
    def test_writes_each_storys_opening_and_the_text_it_replaces(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        made = open_stories(*paths, FakeOpener({BIALIK["he_name"]: BIALIK_OPENING}))

        bialik = entries(paths[1])[BIALIK["he_name"]]
        assert bialik["opening"] == BIALIK_OPENING["opening"]
        assert bialik["replaces"] == "Poet and translator."
        assert bialik["text"] == BIALIK["text"]
        assert len(bialik["opening_hash"]) == 64
        assert made == [(BIALIK["he_name"], BIALIK_OPENING["opening"])]

    def test_tells_claude_every_street_the_story_is_told_on(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [SHABAZI], ROWS)
        opener = FakeOpener()
        open_stories(*paths, opener)
        assert opener.asked == [(SHABAZI["he_name"], ["Shabazi", "Shabazi Alley"])]

    def test_leaves_out_entries_that_tell_no_street(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [UNTOLD], ROWS)
        opener = FakeOpener()
        open_stories(*paths, opener)
        assert opener.asked == []
        assert "opening" not in entries(paths[1])[UNTOLD["he_name"]]

    def test_only_the_named_entries(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK, SHABAZI], ROWS)
        opener = FakeOpener()
        open_stories(*paths, opener, names=[SHABAZI["he_name"]])
        assert [name for name, _ in opener.asked] == [SHABAZI["he_name"]]

    def test_skips_stories_already_opened_from_the_same_text(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        open_stories(*paths, FakeOpener({BIALIK["he_name"]: BIALIK_OPENING}))

        opener = FakeOpener()
        open_stories(*paths, opener)
        assert opener.asked == []

    def test_opens_again_when_the_text_changes(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        open_stories(*paths, FakeOpener({BIALIK["he_name"]: BIALIK_OPENING}))
        en = json.loads(paths[1].read_text())
        en["entries"][0]["text"] = "Poet and translator. Born in Russia."
        paths[1].write_text(json.dumps(en))

        opener = FakeOpener({BIALIK["he_name"]: BIALIK_OPENING})
        open_stories(*paths, opener)
        assert len(opener.asked) == 1

    def test_opens_again_when_a_street_is_renamed(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        open_stories(*paths, FakeOpener({BIALIK["he_name"]: BIALIK_OPENING}))
        renamed = [row("ביאליק", "Bialik Square", "ביאליק, חיים נחמן")]
        paths[0].write_text(json.dumps({"streets": renamed}))

        opener = FakeOpener({BIALIK["he_name"]: BIALIK_OPENING})
        open_stories(*paths, opener)
        assert opener.asked == [(BIALIK["he_name"], ["Bialik Square"])]

    def test_keeps_openings_when_the_prompt_changes(
        self, tmp_path: Path, monkeypatch: pytest.MonkeyPatch
    ) -> None:
        # Writing every opening again costs money, so a better prompt is only for new stories,
        # and for openings that fail a check.
        paths = write_files(tmp_path, [BIALIK], ROWS)
        open_stories(*paths, FakeOpener({BIALIK["he_name"]: BIALIK_OPENING}))
        monkeypatch.setattr(opening, "PROMPT", "A better prompt.")
        monkeypatch.setattr(opening, "SHAPES", ["A new shape."])

        opener = FakeOpener()
        open_stories(*paths, opener)
        assert opener.asked == []

    def test_opens_again_when_an_opening_no_longer_passes_the_checks(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        open_stories(*paths, FakeOpener({BIALIK["he_name"]: BIALIK_OPENING}))
        en = json.loads(paths[1].read_text())
        en["entries"][0]["opening"] = (
            "Bialik Street — named for Hayim Nahman Bialik, poet and translator."
        )
        paths[1].write_text(json.dumps(en))

        opener = FakeOpener({BIALIK["he_name"]: BIALIK_OPENING})
        open_stories(*paths, opener)
        assert len(opener.asked) == 1
        assert entries(paths[1])[BIALIK["he_name"]]["opening"] == BIALIK_OPENING["opening"]

    @pytest.mark.parametrize(
        "reply",
        [
            # An opening can end partway through a sentence, if the text it replaces does too.
            {
                "opening": "Bialik Street is named for Hayim Nahman Bialik, poet and translator,",
                "replaces": "Poet and translator,",
                "text": "Poet and translator, born in Ukraine.",
            },
            # Words it takes in from what it replaces may well come up again later in the text.
            {
                "opening": "Bialik Street is named for H. N. Bialik, a poet born in Ukraine.",
                "replaces": "A poet born in Ukraine.",
                "text": "A poet born in Ukraine. He left, as a poet born in Ukraine often did.",
            },
        ],
    )
    def test_keeps_an_opening_that_fits(self, tmp_path: Path, reply: dict) -> None:
        reply = dict(reply)
        entry = {**BIALIK, "text": reply.pop("text")}
        paths = write_files(tmp_path, [entry], ROWS)
        assert open_stories(*paths, FakeOpener({BIALIK["he_name"]: reply})) != []

    def test_keeps_an_opening_that_carries_the_words_it_replaces_in_another_form(
        self, tmp_path: Path
    ) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        reply = {
            "opening": "Bialik Street remembers Hayim Nahman Bialik, a poet and a translator.",
            "replaces": "Poet and translator.",
        }
        assert open_stories(*paths, FakeOpener({BIALIK["he_name"]: reply})) != []

    def test_asks_once_more_with_what_was_wrong(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        wrong = {
            "opening": "Bialik Street is named for a poet.",
            "replaces": "Poet and translator.",
        }
        opener = FakeOpener({BIALIK["he_name"]: [wrong, BIALIK_OPENING]})

        made = open_stories(*paths, opener)

        assert made == [(BIALIK["he_name"], BIALIK_OPENING["opening"])]
        assert opener.told[0] is None
        assert opener.told[1] is not None
        assert opener.told[1]["opening"] == wrong["opening"]
        assert "translator" in opener.told[1]["problem"]

    def test_carries_on_past_a_story_claude_cant_open(self, tmp_path: Path) -> None:
        paths = write_files(tmp_path, [BIALIK, SHABAZI], ROWS)

        class Failing(FakeOpener):
            def __call__(
                self, entry: dict, streets: list[str], rejected: dict | None = None
            ) -> dict:
                if entry["he_name"] == BIALIK["he_name"]:
                    raise RuntimeError("Claude stopped with max_tokens")
                return super().__call__(entry, streets, rejected)

        made = open_stories(*paths, Failing())

        assert [name for name, _ in made] == [SHABAZI["he_name"]]
        assert "opening" not in entries(paths[1])[BIALIK["he_name"]]

    def test_small_words_can_go(self, tmp_path: Path) -> None:
        tarmav = english('תרמ"ב', "Tarmav", "In this year, 1882, much happened.")
        rows = [row('תרמ"ב', "Tarmav", 'תרמ"ב')]
        paths = write_files(tmp_path, [tarmav], rows)
        reply = {
            "opening": "Tarmav is the year 1882, when much happened.",
            "replaces": "In this year, 1882, much happened.",
        }
        assert open_stories(*paths, FakeOpener({tarmav["he_name"]: reply})) != []

    @pytest.mark.parametrize(
        "reply",
        [
            # What it replaces must be the start of the text, or the story would lose words.
            {"opening": "Bialik Street is named for a poet.", "replaces": "Born in Ukraine."},
            # No em dashes or interpuncts in what the app shows.
            {"opening": "Bialik Street — named for a poet.", "replaces": "Poet and translator."},
            {"opening": "Bialik Street · a poet.", "replaces": "Poet and translator."},
            # It has to keep every word that matters from what it replaces, so nothing's lost.
            {
                "opening": "Bialik Street is named for the poet Hayim Nahman Bialik.",
                "replaces": "Poet and translator.",
            },
            # Long openings are hard to follow by ear.
            {
                "opening": "Bialik Street is named for Hayim Nahman Bialik, "
                + "a poet, " * 20
                + "and translator.",
                "replaces": "",
            },
            # What it replaces has to end where a sentence does, or the story goes on mid-sentence.
            {
                "opening": "Bialik Street is named for Hayim Nahman Bialik, "
                "poet and translator, born in Ukraine.",
                "replaces": "Poet and translator. Born",
            },
            # An opening that replaces nothing mustn't say what the text then says again.
            {
                "opening": "Bialik Street is named for a poet and translator, born in Ukraine.",
                "replaces": "",
            },
            # It has to name the street.
            {"opening": "He was a poet.", "replaces": "Poet and translator."},
        ],
    )
    def test_leaves_out_an_opening_that_doesnt_fit(self, tmp_path: Path, reply: dict) -> None:
        paths = write_files(tmp_path, [BIALIK], ROWS)
        made = open_stories(*paths, FakeOpener({BIALIK["he_name"]: reply}))
        assert made == []
        assert "opening" not in entries(paths[1])[BIALIK["he_name"]]

    def test_leaves_out_an_opening_that_replaces_nothing_but_repeats_the_first_sentence(
        self, tmp_path: Path
    ) -> None:
        # The same facts in other words, so no run of five words gives it away.
        balfour = english(
            "בלפור",
            "Lord Balfour",
            "Prime Minister of Britain (1902–1905) and Foreign Secretary. He visited in 1925.",
        )
        reply = {
            "opening": "Balfour Street is named for Lord Balfour, Prime Minister of Britain "
            "from 1902 to 1905.",
            "replaces": "",
        }
        paths = write_files(tmp_path, [balfour], [row("בלפור", "Balfour", "בלפור")])
        assert open_stories(*paths, FakeOpener({"בלפור": reply})) == []

    def test_finds_the_first_sentence_when_it_ends_in_a_quote(self, tmp_path: Path) -> None:
        bielski = english(
            "האחים בילסקי",
            "Bielski Brothers",
            'Known as the "Bielski Partisans." They were Jewish partisans from western Belarus.',
        )
        reply = {
            "opening": "Bielski Brothers Street is named for Jewish partisans in western Belarus.",
            "replaces": "",
        }
        paths = write_files(
            tmp_path, [bielski], [row("האחים בילסקי", "Bielski Brothers", "האחים בילסקי")]
        )
        assert open_stories(*paths, FakeOpener({"האחים בילסקי": reply})) != []


class TestShapeFor:
    def test_gives_a_story_the_same_shape_every_time(self) -> None:
        assert shape_for("ביאליק, חיים נחמן") == shape_for("ביאליק, חיים נחמן")

    def test_spreads_stories_over_the_shapes(self) -> None:
        names = [f"entry {i}" for i in range(60)]
        assert {shape_for(name) for name in names} == set(SHAPES)


class FakeMessages:
    def __init__(self, reply: str, stop_reason: str = "end_turn") -> None:
        self.reply, self.stop_reason = reply, stop_reason
        self.requests: list[dict] = []

    def create(self, **request: object) -> SimpleNamespace:
        self.requests.append(request)
        block = SimpleNamespace(type="text", text=self.reply)
        return SimpleNamespace(content=[block], stop_reason=self.stop_reason)


class TestClaudeOpener:
    def test_sends_the_story_and_its_streets_and_reads_the_opening(self) -> None:
        messages = FakeMessages(json.dumps(BIALIK_OPENING))
        opener = ClaudeOpener(SimpleNamespace(messages=messages))

        assert opener(BIALIK, ["Bialik"]) == BIALIK_OPENING
        sent = json.loads(messages.requests[0]["messages"][0]["content"])  # type: ignore[index]
        assert sent == {
            "name": BIALIK["name"],
            "text": BIALIK["text"],
            "streets": ["Bialik"],
            "shape": shape_for(BIALIK["he_name"]),
        }

    def test_fails_when_claude_doesnt_finish(self) -> None:
        opener = ClaudeOpener(SimpleNamespace(messages=FakeMessages("{", "max_tokens")))
        with pytest.raises(RuntimeError):
            opener(BIALIK, ["Bialik"])
