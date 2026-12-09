"""Tests for parsing the municipality's PDF of the people streets were named after since 2005.

The samples are hand-made in the style of `pdftotext -layout`'s output for the real PDF:
hidden direction marks round every run, blank lines between paragraphs, a page number at
the foot of each page, and numbers moved about, as in "( – )2003-1919" for "(1919-2003) –".
"""

import json
from pathlib import Path

from derech_agav_pipeline.street_guide.fetch import fetch_guide
from derech_agav_pipeline.street_guide.since_2005 import parse_since_2005

# Hidden right-to-left and left-to-right embeddings, as pdftotext writes them.
RLE, PDF, LRE = "\u202b", "\u202c", "\u202a"

TITLE = f"{RLE}אישים בשמות הרחובות של תל אביב {LRE}-{PDF}יפו משנת {LRE}2005{PDF}{PDF}\n\n"


def page(*lines: str, number: int = 1) -> str:
    """One page of the PDF's text, with its page number at the foot."""
    body = "\n".join(f"{RLE}{line}{PDF}" if line else "" for line in lines)
    return f"{body}\n\n\n                    {RLE}{LRE}{number}{PDF}{PDF}\n\f"


class TestParseSince2005:
    def test_reads_a_heading_with_the_years_moved_inside_the_brackets(self) -> None:
        text = TITLE + page("אבנור חנה ( – )2003-1919משפטנית .נולדה בוורשה.")

        [entry] = parse_since_2005(text)

        assert (entry.name, entry.born, entry.died) == ("אבנור חנה", 1919, 2003)
        assert entry.text == "משפטנית. נולדה בוורשה."

    def test_records_no_revision_and_the_letter_the_name_starts_with(self) -> None:
        text = TITLE + page("אבנור חנה ( – )2003-1919משפטנית.")

        [entry] = parse_since_2005(text)

        assert (entry.letter, entry.revision, entry.see) == ("א", None, None)

    def test_reads_a_title_and_other_names(self) -> None:
        text = TITLE + page(
            "גרציאני יצחק (זיקו) ( – )2003-1924מנצח.",
            "",
            "ניסים יצחק ,רב ( – )1981-1895הראשון לציון.",
        )

        zico, nissim = parse_since_2005(text)

        assert (zico.name, zico.other_names) == ("גרציאני יצחק", ["זיקו"])
        assert nissim.name == "ניסים יצחק, רב"

    def test_reads_a_heading_with_a_hyphen_or_no_years(self) -> None:
        text = TITLE + page(
            "בן-דוד חיים ( – )1967-1919נולד בווינה.",
            "",
            "רצאבי זכריה -נולד בתימן.",
            "",
            "משפחת חלפי :שמשון ( - )1997-1912משורר.",
        )

        assert [e.name for e in parse_since_2005(text)] == [
            "בן-דוד חיים",
            "רצאבי זכריה",
            "משפחת חלפי",
        ]

    def test_reads_a_year_of_death_alone(self) -> None:
        text = TITLE + page("אג'ימן ישעיהו (נפטר ב – )1826-יזם ומייסד בית עולים ביפו.")

        [entry] = parse_since_2005(text)

        assert (entry.born, entry.died) == (None, 1826)
        assert entry.text == "יזם ומייסד בית עולים ביפו."

    def test_leaves_a_year_of_death_out_of_a_couple_s_other_names(self) -> None:
        text = TITLE + page("וייסר חנה (נפטרה ב )1965-ומרדכי ( – )1918-1876משפחת מייסדי העיר.")

        [entry] = parse_since_2005(text)

        assert (entry.name, entry.other_names) == ("וייסר חנה ומרדכי", [])

    def test_puts_years_after_a_prefix_back_together(self) -> None:
        text = TITLE + page("אדמון ידידיה (- )1982-1894מלחין .עלה ארצה ב .1906-למד בבית המדרש.")

        [entry] = parse_since_2005(text)

        assert entry.text == "מלחין. עלה ארצה ב־1906. למד בבית המדרש."

    def test_joins_an_entry_that_runs_onto_the_next_page(self) -> None:
        text = (
            TITLE
            + page(
                "אוורבוך ג'ניה ( – )1977-1909מחלוצות האדריכלות .שבה לארץ",
            )
            + page(
                "והחלה לעבוד במחלקה הטכנית.",
                "",
                "אולשן יצחק ( – )1983-1895משפטן.",
                number=2,
            )
        )

        first, second = parse_since_2005(text)

        assert first.text == "מחלוצות האדריכלות. שבה לארץ והחלה לעבוד במחלקה הטכנית."
        assert second.name == "אולשן יצחק"

    def test_joins_a_word_broken_at_the_end_of_a_line(self) -> None:
        text = TITLE + page("אבנור חנה ( – )2003-1919הייתה שופטת בתל-", "אביב.")

        [entry] = parse_since_2005(text)

        assert entry.text == "הייתה שופטת בתל-אביב."


class TestFetchGuideWithTheStreetsSince2005:
    def test_adds_the_entries_after_the_guide_s(self, tmp_path: Path) -> None:
        out = tmp_path / "street-guide.json"
        since_2005 = TITLE + page("אבנור חנה ( – )2003-1919משפטנית.")

        fetch_guide(out, letters=["ש"], get_json=wikisource, get_since_2005=lambda: since_2005)

        guide = json.loads(out.read_text())
        assert [(e["name"], e["revision"]) for e in guide["entries"]] == [
            ("שקד", 1067759),
            ("אבנור חנה", None),
        ]
        assert guide["since_2005"].endswith(".pdf")

    def test_updates_an_entry_the_guide_already_has_keeping_its_name(self, tmp_path: Path) -> None:
        out = tmp_path / "street-guide.json"
        since_2005 = TITLE + page("שקד ( – )2003-1919עץ אחר, עם יותר.")

        fetch_guide(out, letters=["ש"], get_json=wikisource, get_since_2005=lambda: since_2005)

        [entry] = json.loads(out.read_text())["entries"]
        assert (entry["name"], entry["letter"]) == ("שקד", "ש")
        assert (entry["text"], entry["born"], entry["died"]) == ("עץ אחר, עם יותר.", 1919, 2003)
        assert entry["revision"] is None


def wikisource(url: str) -> dict:
    """Answers the MediaWiki API's query with one page, for the letter ש."""
    revision = {"revid": 1067759, "slots": {"main": {"content": "== שקד ==\nעץ."}}}
    return {"query": {"pages": [{"title": "מדריך רחובות תל אביב יפו/ש", "revisions": [revision]}]}}
