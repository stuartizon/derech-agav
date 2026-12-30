"""Tests for the page for reviewing the recorded stories in a browser."""

from html.parser import HTMLParser

from derech_agav_pipeline.recordings.review import review_page

RACHEL = {
    "id": 1570,
    "he_name": "רחל",
    "name": "Rachel",
    "text": "Rachel settled in Rehovot & wrote <poems>.",
    "opening": "Rachel Street is named for a poet.",
    "replaces": "",
}
SHABAZI = {
    "id": 1801,
    "he_name": "שבזי, שלום",
    "name": "Shalom Shabazi",
    "text": "He was born in Shabaz.",
    "opening": "Shabazi Street.",
    "replaces": "",
}
HERZL = {
    "id": 532,
    "he_name": "הרצל",
    "name": "Herzl",
    "text": "Herzl dreamed of a state.",
    "opening": "Herzl Street.",
    "replaces": "",
}
POINTED = {"Rachel": "רָחֵל", "Rehovot": None}


def recording(
    sha256: str,
    seconds: float = 61.5,
    recorded_at: str | None = None,
    problems: list[dict] | None = None,
) -> dict:
    made = {
        "sha256": sha256,
        "seconds": seconds,
    }
    if recorded_at:
        made["recorded_at"] = recorded_at
    if problems:
        made["problems"] = problems
    return made


class Page(HTMLParser):
    """The stories on a page, in order: their names, audio, marks and text."""

    def __init__(self, html: str) -> None:
        super().__init__()
        self.stories: list[dict] = []
        self._field: str | None = None
        self.feed(html)

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        attributes = dict(attrs)
        classes = (attributes.get("class") or "").split()
        if tag == "article":
            self.stories.append(
                {"text": "", "spoken": "", "name": "", "mark": "", "when": "", "problems": ""}
            )
        elif tag == "audio":
            self.stories[-1]["audio"] = attributes["src"]
        for field in ("name", "mark", "text", "spoken", "when", "problems"):
            if field in classes:
                self._field = field

    def handle_endtag(self, tag: str) -> None:
        if tag in ("h2", "span", "p", "div", "ul"):
            self._field = None

    def handle_data(self, data: str) -> None:
        if self._field:
            self.stories[-1][self._field] += data


def test_plays_the_opus_the_app_plays_where_there_is_one() -> None:
    made = {"1570": recording("aaa") | {"opus_sha256": "ooo"}}

    [rachel] = Page(review_page([RACHEL], POINTED, made, {})).stories

    assert rachel["audio"] == "/app/audio/ooo.ogg"


def test_lists_every_recorded_story_with_its_audio_and_both_texts() -> None:
    page = Page(
        review_page(
            [RACHEL, SHABAZI, HERZL],
            POINTED,
            {"1570": recording("aaa")},
            {"1570": recording("aaa")},
        )
    )
    [rachel] = page.stories
    assert rachel["name"] == "Rachel"
    # The page is on R2 too, in review/, beside app/.
    assert rachel["audio"] == "/app/audio/aaa.mp3"
    assert (
        rachel["text"]
        == "Rachel Street is named for a poet. Rachel settled in Rehovot & wrote <poems>."
    )
    assert (
        rachel["spoken"]
        == "רָחֵל Street is named for a poet. רָחֵל settled in Rehovot & wrote <poems>."
    )
    assert rachel["mark"] == ""


def test_puts_new_and_re_taken_stories_first_and_marks_them() -> None:
    recordings = {"1570": recording("aaa"), "1801": recording("new"), "532": recording("bbb")}
    before = {"1570": recording("aaa"), "1801": recording("old")}
    page = Page(review_page([RACHEL, SHABAZI, HERZL], POINTED, recordings, before))
    assert [(story["name"], story["mark"]) for story in page.stories] == [
        ("Herzl", "New"),
        ("Shalom Shabazi", "Re-taken"),
        ("Rachel", ""),
    ]


def test_puts_the_newest_takes_first_and_says_when_they_were_recorded() -> None:
    recordings = {
        "1570": recording("aaa"),
        "1801": recording("new", recorded_at="2026-12-12T07:41:05Z"),
        "532": recording("bbb", recorded_at="2026-12-11T21:05:00Z"),
    }
    before = {"1570": recording("aaa"), "1801": recording("old")}
    page = Page(review_page([RACHEL, SHABAZI, HERZL], POINTED, recordings, before))
    assert [(story["name"], story["when"]) for story in page.stories] == [
        ("Shalom Shabazi", "Recorded 12 Dec, 09:41"),
        ("Herzl", "Recorded 11 Dec, 23:05"),
        ("Rachel", ""),
    ]


def test_puts_takes_the_check_flagged_first_with_what_was_written_and_heard() -> None:
    problems = [{"written": "Shabazi", "heard": "Shabatzi"}]
    recordings = {
        "1570": recording("aaa", recorded_at="2026-12-12T07:41:05Z"),
        "1801": recording("bbb", recorded_at="2026-12-11T21:05:00Z", problems=problems),
    }
    page = Page(review_page([RACHEL, SHABAZI], POINTED, recordings, recordings))
    assert [story["name"] for story in page.stories] == ["Shalom Shabazi", "Rachel"]
    assert page.stories[0]["problems"] == "Written Shabazi, heard Shabatzi"
    assert page.stories[1]["problems"] == ""
