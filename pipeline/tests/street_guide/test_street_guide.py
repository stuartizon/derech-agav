"""Tests for parsing the municipal street guide from its Wikisource wiki text.

The samples are hand-made, but copied in style from the real pages, hidden marks and all.
"""

import json
from pathlib import Path

from derech_agav_pipeline.street_guide.fetch import LETTERS, fetch_guide
from derech_agav_pipeline.street_guide.parse import (
    Entry,
    clean_wikitext,
    parse_heading,
    parse_page,
)

# Hidden right-to-left and left-to-right marks, as pasted in from the PDF.
RLE, PDF, LRE, RLM = "\u202b", "\u202c", "\u202a", "\u200f"


class TestCleanWikitext:
    def test_keeps_plain_text(self) -> None:
        assert clean_wikitext('מפקד האצ"ל באירופה.') == 'מפקד האצ"ל באירופה.'

    def test_removes_hidden_direction_marks(self) -> None:
        assert clean_wikitext(f"{RLE}{RLE}שם ספרו{PDF} של {LRE}1829{PDF}{RLM}") == "שם ספרו של 1829"

    def test_keeps_a_link_s_label(self) -> None:
        text = "בשכונת [[מדריך רחובות תל אביב יפו/נ#נוה שלום|נוה שלום]], ו[[תל אביב]]"
        assert clean_wikitext(text) == "בשכונת נוה שלום, ותל אביב"

    def test_keeps_an_external_link_s_label(self) -> None:
        assert clean_wikitext("ראו [http://example.org האתר] שם") == "ראו האתר שם"

    def test_quotes_a_quotation_with_its_source(self) -> None:
        text = "{{ציטוטון|בְּנֵי יֶפֶת גֹּמֶר|[[בראשית י ב|בראשית, י]]}}; וגם {{ציטוטון|אלטלנה}}"
        assert clean_wikitext(text) == '"בְּנֵי יֶפֶת גֹּמֶר" (בראשית, י); וגם "אלטלנה"'

    def test_finds_a_quotation_template_behind_a_hidden_mark(self) -> None:
        assert clean_wikitext(f"{{{{{RLE}ציטוטון|נס הרים}}}}") == '"נס הרים"'

    def test_drops_editors_notes_and_anchors(self) -> None:
        text = "{{עוגן|אבא ושרה}}עשהאל{{הערה|במקור יש גם תמונה{{ש}}של הנמל}} בן צרויה"
        assert clean_wikitext(text) == "עשהאל בן צרויה"

    def test_keeps_the_text_of_formatting_templates(self) -> None:
        text = "{{הק|אבנר}} בן נר ודון {{מח|יצחק אברבנאל|אַבְּרָבַּנאל}}{{כ}}"
        assert clean_wikitext(text) == "אבנר בן נר ודון אַבְּרָבַּנאל"

    def test_keeps_a_link_label_with_brackets_in_it(self) -> None:
        text = "ראו [[מדריך רחובות תל אביב יפו/ר#רבי פנחס|רבי פנחס [בן יאיר]]]"
        assert clean_wikitext(text) == "ראו רבי פנחס [בן יאיר]"

    def test_drops_the_markup_of_an_unclosed_link_or_template(self) -> None:
        text = "לפי [[… תכנית בניין־ערים. רוני ורצון.{{הערה|בספר של העירייה"
        assert clean_wikitext(text) == "לפי … תכנית בניין־ערים. רוני ורצון.בספר של העירייה"

    def test_removes_bold(self) -> None:
        assert clean_wikitext("'''ר'''אשי '''ת'''יבות") == "ראשי תיבות"

    def test_joins_lines_into_paragraphs(self) -> None:
        text = "התפרסם בסגנון לבושו \n  כיהודי המזרח.{{ש}}{{ש}}כתב ספרים.\n\n\nנוספים."
        assert clean_wikitext(text) == "התפרסם בסגנון לבושו כיהודי המזרח.\n\nכתב ספרים.\n\nנוספים."

    def test_joins_a_line_that_breaks_after_a_hyphen_without_a_space(self) -> None:
        assert clean_wikitext("ועלה ארצה ב־\n1905; גר ביפו") == "ועלה ארצה ב־1905; גר ביפו"

    def test_drops_the_markers_of_cross_references(self) -> None:
        text = 'מפקד האצ"ל* באירופה, עם הרצל*. ובאחוזת בית*'
        assert clean_wikitext(text) == 'מפקד האצ"ל באירופה, עם הרצל. ובאחוזת בית'

    def test_keeps_a_bullet(self) -> None:
        assert clean_wikitext("סמל העיר.\n\n* אבוקה במוזיאון") == "סמל העיר.\n\n* אבוקה במוזיאון"

    def test_moves_a_space_from_before_a_comma_or_full_stop_to_after_it(self) -> None:
        text = '"הנדיב הידוע" ,מוכר בתוארו :הברון רוטשילד .בן למשפחת בנקאים'
        assert clean_wikitext(text) == '"הנדיב הידוע", מוכר בתוארו: הברון רוטשילד. בן למשפחת בנקאים'

    def test_keeps_an_ellipsis_at_the_start_of_a_quotation(self) -> None:
        assert clean_wikitext("בתנך: ...מבני יהודה") == "בתנך: ...מבני יהודה"

    def test_moves_a_space_from_before_a_number_to_after_it(self) -> None:
        text = "ב־ 1947ברח ללבנון, ורכשו 10 דונמים מ־ 100דונם"
        assert clean_wikitext(text) == "ב־1947 ברח ללבנון, ורכשו 10 דונמים מ־100 דונם"

    def test_moves_a_comma_or_full_stop_from_before_a_number_to_after_it(self) -> None:
        text = "שהוקמה ב־ ,1954לא הרחק. כבר ב־ .1912יזמת הבנייה"
        assert clean_wikitext(text) == "שהוקמה ב־1954, לא הרחק. כבר ב־1912. יזמת הבנייה"

    def test_moves_punctuation_after_a_number_after_a_dash(self) -> None:
        text = "בהסתדרות ב־ ;1951–1956שר העבודה, ועלה ב– 1920והרצה"
        assert clean_wikitext(text) == "בהסתדרות ב־1951–1956; שר העבודה, ועלה ב–1920 והרצה"

    def test_moves_punctuation_from_before_a_number_to_after_it(self) -> None:
        assert clean_wikitext("בתפקידו עד .1925כונה") == "בתפקידו עד 1925. כונה"

    def test_moves_punctuation_from_before_a_number_at_the_end_of_a_sentence(self) -> None:
        text = "בכתבי עת מאז .1878 מתח ביקורת, וב־ .1918 ערבים תקפו. ונרצחו במאי .1921"
        assert clean_wikitext(text) == (
            "בכתבי עת מאז 1878. מתח ביקורת, וב־1918. ערבים תקפו. ונרצחו במאי 1921."
        )

    def test_moves_a_comma_from_before_a_large_number(self) -> None:
        assert clean_wikitext("נוספו עוד כ– ,10,000 בהם") == "נוספו עוד כ–10,000, בהם"

    def test_drops_an_aside_about_wikipedia_without_a_link(self) -> None:
        assert clean_wikitext("בספר זהב (על ספר זהב בויקיפדיה) בירושלים.") == "בספר זהב בירושלים."

    def test_separates_a_number_from_the_word_after_it(self) -> None:
        assert clean_wikitext("לפני כן ( 30שנה") == "לפני כן ( 30 שנה"

    def test_joins_a_number_to_the_hyphen_before_it(self) -> None:
        assert clean_wikitext("מסתבר שב־ 1954 נדרשו") == "מסתבר שב־1954 נדרשו"

    def test_puts_a_range_of_years_in_order(self) -> None:
        text = "גר בפאריז ב־1914–1880, ובלונדון ב־1920–1923; הקים ב־ 1932–1927את התחנה"
        assert clean_wikitext(text) == (
            "גר בפאריז ב־1880–1914, ובלונדון ב־1920–1923; הקים ב־1927–1932 את התחנה"
        )

    def test_drops_an_aside_that_links_to_wikipedia(self) -> None:
        text = 'ניסח את "תכנית באזל" ([[w:תכנית באזל|תכנית באזל בויקיפדיה]]), והחלפת המושג'
        assert clean_wikitext(text) == 'ניסח את "תכנית באזל", והחלפת המושג'

    def test_keeps_the_label_of_a_link_to_wikipedia_in_a_sentence(self) -> None:
        assert clean_wikitext("בזכריה. [[w:גלגל המזלות#דלי|מזלו דלי]].") == "בזכריה. מזלו דלי."

    def test_drops_a_line_that_links_to_wikipedia(self) -> None:
        text = "בויקיפדיה עברי :[[w:כהן, אלי|כהן, אלי]]\nאיש מודיעין ישראלי"
        assert clean_wikitext(text) == "איש מודיעין ישראלי"


class TestParseHeading:
    def test_a_place_or_idea(self) -> None:
        heading = parse_heading("תובל")
        assert heading.name == "תובל"
        assert heading.other_names == []
        assert heading.street_type is None
        assert (heading.born, heading.died) == (None, None)
        assert heading.see is None

    def test_surname_first_name_and_years(self) -> None:
        # The years come out backwards, death first, once the hidden marks are gone.
        heading = parse_heading("דיזנגוף, מאיר 1936-1861")
        assert heading.name == "דיזנגוף, מאיר"
        assert (heading.born, heading.died) == (1861, 1936)

    def test_without_a_comma_as_in_bet_and_gimel(self) -> None:
        heading = parse_heading("ביאליק חיים נחמן 1934-1873")
        assert heading.name == "ביאליק חיים נחמן"
        assert (heading.born, heading.died) == (1873, 1934)

    def test_first_name_first_as_in_alef(self) -> None:
        heading = parse_heading("שאול אֲביגוּר (1970–1899)")
        assert heading.name == "שאול אֲביגוּר"
        assert (heading.born, heading.died) == (1899, 1970)

    def test_another_name_in_brackets(self) -> None:
        heading = parse_heading(f"תבין, אלי [עזר יעקב] ({LRE}(1994–1919{PDF}{PDF}")
        assert heading.name == "תבין, אלי"
        assert heading.other_names == ["עזר יעקב"]
        assert (heading.born, heading.died) == (1919, 1994)

    def test_broken_brackets_and_commas_on_the_later_pages(self) -> None:
        heading = parse_heading('נורדאו ,מקס [שמחה מאיר זידפלד], ד"ר ((1923–1849 [שדרות]')
        assert heading.name == 'נורדאו, מקס, ד"ר'
        assert heading.other_names == ["שמחה מאיר זידפלד"]
        assert heading.street_type == "שדרות"
        assert (heading.born, heading.died) == (1849, 1923)

    def test_a_street_type_with_only_its_closing_bracket(self) -> None:
        heading = parse_heading("סמאטס ,יאן (] (1950-1870שדרות]")
        assert heading.name == "סמאטס, יאן"
        assert heading.street_type == "שדרות"
        assert (heading.born, heading.died) == (1870, 1950)

    def test_an_unclosed_bracket(self) -> None:
        heading = parse_heading("גדעון [בן יואש")
        assert heading.name == "גדעון"
        assert heading.other_names == ["בן יואש"]

    def test_a_note_in_brackets_without_years(self) -> None:
        heading = parse_heading("לאה ודוד (איזמוז'יק")
        assert heading.name == "לאה ודוד"
        assert heading.other_names == ["איזמוז'יק"]

    def test_leaves_the_century_out_of_the_name(self) -> None:
        heading = parse_heading(f"{RLE}{RLE}שבזי{LRE} ,{PDF}שלום (המאה ה־{LRE}(17{PDF}{PDF}")
        assert (heading.name, heading.other_names) == ("שבזי, שלום", [])

    def test_leaves_out_a_century_in_brackets(self) -> None:
        heading = parse_heading("רבי עקיבא [בן יוסף] (המאה ה־(2")
        assert (heading.name, heading.other_names) == ("רבי עקיבא", ["בן יוסף"])
        assert parse_heading("שרירא גאון (המאה ה־10)").other_names == []

    def test_leaves_out_other_notes_on_when_someone_lived(self) -> None:
        assert parse_heading('מרים החשמונאית (המאה הראשונה לפנה"ס)').other_names == []

    def test_reads_the_year_someone_was_born_or_died(self) -> None:
        born = parse_heading("קוץ', אד (נולד ב־(1924")
        assert (born.name, born.other_names, born.born, born.died) == ("קוץ', אד", [], 1924, None)
        died = parse_heading("פרלוק, משה (נפטר ב־(1980")
        assert (died.name, died.born, died.died) == ("פרלוק, משה", None, 1980)

    def test_a_pointer_to_another_entry(self) -> None:
        heading = parse_heading(
            "נופך, יצחק – ראו [[מדריך רחובות תל אביב יפו/ה#השופט נופך|השופט נופך]]"
        )
        assert heading.name == "נופך, יצחק"
        assert heading.see == "השופט נופך"

    def test_a_pointer_without_a_link(self) -> None:
        heading = parse_heading("גורדון של – ראו שלג")
        assert heading.name == "גורדון של"
        assert heading.see == "שלג"


# A page in the style of the real ones: banners before the first entry, then entries,
# with footnotes at the end.
PAGE = f"""{{{{להשלים|סיבה=דרושה עריכה רבה נוספת.}}}}

{{{{רשיון CC by|מוגש באדיבות עיריית תל־אביב-יפו.}}}}

== תבין, אלי [עזר יעקב] ({LRE}(1994–1919{PDF}{PDF} ==
{RLE}מפקד האצ"ל* באירופה. נולד בפולין,{PDF}
{RLE}עלה לארץ־ישראל ב־1938.{PDF}

== תובל ==
מבני יפת*.

== נופך, יצחק – ראו [[מדריך רחובות תל אביב יפו/ה#השופט נופך|השופט נופך]] ==

== הערות שוליים ==
<references/>
"""


class TestParsePage:
    def test_reads_each_entry_in_order(self) -> None:
        entries = parse_page(PAGE, letter="ת", revision=707410)
        assert [e.name for e in entries] == ["תבין, אלי", "תובל", "נופך, יצחק"]

    def test_reads_an_entry_s_heading_and_text(self) -> None:
        entry = parse_page(PAGE, letter="ת", revision=707410)[0]
        assert entry == Entry(
            name="תבין, אלי",
            other_names=["עזר יעקב"],
            street_type=None,
            born=1919,
            died=1994,
            see=None,
            text='מפקד האצ"ל באירופה. נולד בפולין, עלה לארץ־ישראל ב־1938.',
            letter="ת",
            revision=707410,
        )

    def test_reads_a_heading_without_its_closing_equals_signs(self) -> None:
        page = "== נחליאל ==\nשכונה ליד חדרה*.\n\n==נחלת בנימין{{הערה|על שם מי?{{ש}}}}\nשכונה.\n"
        entries = parse_page(page, letter="נ", revision=707920)
        assert [(e.name, e.text) for e in entries] == [
            ("נחליאל", "שכונה ליד חדרה."),
            ("נחלת בנימין", "שכונה."),
        ]

    def test_reads_a_heading_after_an_unusual_line_break(self) -> None:
        # Unicode's line separator, which some text pasted from a PDF has instead of a newline.
        page = "== נחליאל ==\nשכונה ליד חדרה*.\u2028\u2028==נחלת בנימין==\r\nעל שם שכונה.\n"
        entries = parse_page(page, letter="נ", revision=707920)
        assert [(e.name, e.text) for e in entries] == [
            ("נחליאל", "שכונה ליד חדרה."),
            ("נחלת בנימין", "על שם שכונה."),
        ]

    def test_reads_a_heading_after_an_anchor(self) -> None:
        page = (
            "== נחליאל ==\nשכונה ליד חדרה*.\n\n{{עוגן|נחלת בנימין}}==נחלת בנימין== על שם שכונה.\n"
        )
        entries = parse_page(page, letter="נ", revision=707920)
        assert [(e.name, e.text) for e in entries] == [
            ("נחליאל", "שכונה ליד חדרה."),
            ("נחלת בנימין", "על שם שכונה."),
        ]

    def test_reads_a_heading_with_a_note_over_several_lines(self) -> None:
        page = (
            "== נמל תל־אביב{{הערה|\nהערה: במקור יש כאן תמונה — 1936}} ==\nהוקם ב־1936.\n\n"
            "== שלוש, אהרן ((1920–1829{{הערה|בית אהרן שלוש{{ש}}\n"
            "{{ציטוטון|עוד לא יוסר}} בית הבושת}}==\n"
            "בעל הקרקע.\n"
        )
        entries = parse_page(page, letter="נ", revision=707920)
        assert [(e.name, e.text) for e in entries] == [
            ("נמל תל־אביב", "הוקם ב־1936."),
            ("שלוש, אהרן", "בעל הקרקע."),
        ]

    def test_leaves_out_an_empty_copy_of_a_heading(self) -> None:
        page = '== החרמון ==\nהר בצפון.\n\n== הט"ז ==\nספר.\n\n== החרמון ==\n\n'
        entries = parse_page(page, letter="ה", revision=900011)
        assert [e.name for e in entries] == ["החרמון", 'הט"ז']

    def test_an_empty_alley_points_to_its_street(self) -> None:
        page = "== שמעון בר יוחאי ==\nתנא.\n\n== שמעון בר יוחאי [סמטה] ==\n\n"
        alley = parse_page(page, letter="ש", revision=1067759)[1]
        assert (alley.name, alley.street_type, alley.see) == (
            "שמעון בר יוחאי",
            "סמטה",
            "שמעון בר יוחאי",
        )

    def test_an_entry_that_says_see_above_points_to_the_entry_before(self) -> None:
        page = (
            "== נוה צדק ==\nשכונה.\n\n== נוה צדק [סמטה] ==\nראו לעיל.\n\n== הר ציון ==\nראה לעיל.\n"
        )
        _, alley, mountain = parse_page(page, letter="נ", revision=1)
        assert (alley.see, alley.text, alley.street_type) == ("נוה צדק", "", "סמטה")
        assert (mountain.see, mountain.text) == ("נוה צדק", "")

    def test_an_entry_whose_text_only_points_elsewhere_is_a_pointer(self) -> None:
        page = "== בן זומא שמעון ==\nראו שמעון בן זומא\n\n== אלחנן, יצחק ==\n* ראו יצחק אלחנן\n"
        entries = parse_page(page, letter="ב", revision=1)
        assert [(e.name, e.see, e.text) for e in entries] == [
            ("בן זומא שמעון", "שמעון בן זומא", ""),
            ("אלחנן, יצחק", "יצחק אלחנן", ""),
        ]

    def test_a_pointer_line_in_the_text_is_its_own_entry(self) -> None:
        page = (
            "== בזל ==\nעיר בשווייץ.\n"
            "בחור אליהו – ראו אליהו בחור\nבן סירא שמעון – ראו שמעון בן סירא\n"
        )
        entries = parse_page(page, letter="ב", revision=1)
        assert [(e.name, e.see, e.text) for e in entries] == [
            ("בזל", None, "עיר בשווייץ."),
            ("בחור אליהו", "אליהו בחור", ""),
            ("בן סירא שמעון", "שמעון בן סירא", ""),
        ]

    def test_text_after_a_pointer_line_is_an_entry_whose_heading_was_lost(self) -> None:
        page = (
            "== בזל ==\nעיר בשווייץ.\nבחור אליהו – ראו אליהו בחור\nבחור אליהו\n"
            "בית ביאליק (רחוב ביאליק 60 )\nשבוע לאחר בואו\nלארץ נערך טקס.\n\n== בושם ==\nניחוח.\n"
        )
        entries = parse_page(page, letter="ב", revision=1)
        assert [(e.name, e.other_names, e.see, e.text) for e in entries] == [
            ("בזל", [], None, "עיר בשווייץ."),
            ("בחור אליהו", [], "אליהו בחור", ""),
            ("בית ביאליק", ["רחוב ביאליק 60"], None, "שבוע לאחר בואו לארץ נערך טקס."),
            ("בושם", [], None, "ניחוח."),
        ]

    def test_keeps_a_sentence_that_says_see(self) -> None:
        page = "== בזל ==\nעיר בשווייץ, שבה התכנס הקונגרס – ראו בהמשך.\n"
        [entry] = parse_page(page, letter="ב", revision=1)
        assert entry.text == "עיר בשווייץ, שבה התכנס הקונגרס – ראו בהמשך."

    def test_keeps_a_sentence_that_points_elsewhere_across_lines(self) -> None:
        page = (
            "== המגיד מדובנא ==\nדרשן. נודעו גם המגיד\n"
            "ממזריץ' – ראו דב בר המגיד ממזריץ'; המגיד מקוז'יניץ,\nהמגיד מצ'רנוביל ואחרים.\n"
            "== המליץ ==\nעיתון.\n"
        )
        entries = parse_page(page, letter="ה", revision=1)
        assert [e.name for e in entries] == ["המגיד מדובנא", "המליץ"]

    def test_leaves_out_a_list_of_pointers_that_wraps_across_lines(self) -> None:
        page = "== המליץ ==\nעיתון.\nהמלך אלברט, המלך חירם,\nהמלך כורש – ראו אלברט, חירם, כורש\n"
        [entry] = parse_page(page, letter="ה", revision=1)
        assert entry.text == "עיתון."

    def test_an_anchor_after_a_pointer_line_isnt_a_lost_entry(self) -> None:
        page = (
            "== היתד ==\nכלי עבודה.\nהכהן, מרדכי – ראו בן הלל, מרדכי.\n{{עוגן|הכהן, צדוק}}\n\n"
            "== הכהן, צדוק ==\nרב ראשי.\n"
        )
        entries = parse_page(page, letter="ה", revision=1)
        assert [(e.name, e.see) for e in entries] == [
            ("היתד", None),
            ("הכהן, מרדכי", "בן הלל, מרדכי"),
            ("הכהן, צדוק", None),
        ]

    def test_a_pointer_has_no_text(self) -> None:
        pointer = parse_page(PAGE, letter="ת", revision=707410)[2]
        assert pointer.see == "השופט נופך"
        assert pointer.text == ""


class FakeWikisource:
    """Answers the MediaWiki API's query for pages' latest revisions, from their wiki text."""

    def __init__(self, pages: dict[str, tuple[int, str]]) -> None:
        self.pages = pages
        self.urls: list[str] = []

    def __call__(self, url: str) -> dict:
        self.urls.append(url)
        # Like the real API, the pages don't come back in the order they were asked for.
        return {
            "query": {
                "pages": [
                    {
                        "title": title,
                        "revisions": [{"revid": revid, "slots": {"main": {"content": text}}}],
                    }
                    for title, (revid, text) in sorted(self.pages.items())
                ]
            }
        }


class TestFetchGuide:
    def test_has_a_page_for_every_letter(self) -> None:
        assert list("אבגדהוזחטיכלמנסעפצקרשת") == LETTERS

    def test_writes_every_entry_from_the_latest_revisions(self, tmp_path: Path) -> None:
        wikisource = FakeWikisource(
            {
                "מדריך רחובות תל אביב יפו/ת": (707410, PAGE),
                "מדריך רחובות תל אביב יפו/ש": (1067759, "== שקד ==\nעץ."),
            }
        )
        out = tmp_path / "street-guide.json"

        fetch_guide(out, letters=["ש", "ת"], get_json=wikisource)

        assert len(wikisource.urls) == 1
        assert "revids" not in wikisource.urls[0]
        guide = json.loads(out.read_text())
        assert [(e["letter"], e["name"]) for e in guide["entries"]] == [
            ("ש", "שקד"),
            ("ת", "תבין, אלי"),
            ("ת", "תובל"),
            ("ת", "נופך, יצחק"),
        ]
        assert guide["entries"][0] == {
            "id": 1,
            "name": "שקד",
            "other_names": [],
            "street_type": None,
            "born": None,
            "died": None,
            "see": None,
            "text": "עץ.",
            "letter": "ש",
            "revision": 1067759,
        }

    def test_numbers_the_entries_in_order(self, tmp_path: Path) -> None:
        out = tmp_path / "street-guide.json"

        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ.\n== שקמה ==\nעץ אחר."))

        entries = json.loads(out.read_text())["entries"]
        assert [(e["id"], e["name"]) for e in entries] == [(1, "שקד"), (2, "שקמה")]
        assert next(iter(entries[0])) == "id"

    def test_keeps_each_entry_s_id_and_numbers_new_ones_after_the_highest(
        self, tmp_path: Path
    ) -> None:
        out = tmp_path / "street-guide.json"
        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ.\n== שקמה ==\nעץ אחר."))

        fetch_guide(out, letters=["ש"], get_json=_one_page("== שועל ==\nחיה.\n== שקמה ==\nעץ אחר."))

        entries = json.loads(out.read_text())["entries"]
        # שקד is gone, and its ID is never given to another entry.
        assert [(e["id"], e["name"]) for e in entries] == [(3, "שועל"), (2, "שקמה")]

    def test_never_gives_an_id_again_even_after_the_entry_with_the_highest_is_gone(
        self, tmp_path: Path
    ) -> None:
        out = tmp_path / "street-guide.json"
        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ.\n== שקמה ==\nעץ אחר."))
        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ."))

        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ.\n== שועל ==\nחיה."))

        guide = json.loads(out.read_text())
        assert [(e["id"], e["name"]) for e in guide["entries"]] == [(1, "שקד"), (3, "שועל")]
        assert guide["last_id"] == 3

    def test_keeps_the_id_of_an_entry_whose_heading_was_fixed(self, tmp_path: Path) -> None:
        out = tmp_path / "street-guide.json"
        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ.\n== שקמא ==\nעץ אחר."))

        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ.\n== שקמה ==\nעץ אחר."))

        entries = json.loads(out.read_text())["entries"]
        assert [(e["id"], e["name"]) for e in entries] == [(1, "שקד"), (2, "שקמה")]

    def test_tells_entries_with_the_same_heading_apart_by_their_text(self, tmp_path: Path) -> None:
        out = tmp_path / "street-guide.json"
        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nעץ.\n== שקד ==\nפרי."))

        fetch_guide(out, letters=["ש"], get_json=_one_page("== שקד ==\nפרי.\n== שקד ==\nעץ."))

        entries = json.loads(out.read_text())["entries"]
        assert [(e["id"], e["text"]) for e in entries] == [(2, "פרי."), (1, "עץ.")]


def _one_page(text: str) -> FakeWikisource:
    return FakeWikisource({"מדריך רחובות תל אביב יפו/ש": (1, text)})
