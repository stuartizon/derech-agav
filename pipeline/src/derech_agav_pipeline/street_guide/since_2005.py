"""Parse the municipality's PDF of the people streets have been named after since 2005.

The street guide on Wikisource is the 2005 book. Streets named since then are in a separate
PDF on the municipality's site, "אישים בשמות הרחובות של תל אביב-יפו משנת 2005". Each entry is
a paragraph that starts with its heading: the surname, given name and any title, other names
in brackets, the years, then a dash and the text, as in "אבנור חנה (1919-2003) – משפטנית.".

`pdftotext -layout`, from Poppler, gives the text in reading order with blank lines between
paragraphs, but moves numbers and the punctuation around them, as the PDF copy of the guide's
later letters did: "אבנור חנה ( – )2003-1919משפטנית" and "עלה ארצה ב .1906-למד".
"""

import re
import subprocess
from pathlib import Path

from .parse import Entry, parse_heading, tidy

# Invisible marks that set the direction of text, which pdftotext writes around every run.
_DIRECTION_MARKS = re.compile("[\u200b-\u200f\u202a-\u202e\u2060\u2066-\u2069\ufeff]")

# A page number on a line of its own, at the foot of each page.
_PAGE_NUMBER = re.compile(r"^\s*\d{1,3}\s*$", re.MULTILINE)

# Years in a heading, with the dash after them moved inside the brackets: "( – )2003-1919"
# for "(1919-2003) –", and the same with a year of birth or death: "(נפטר ב – )1826-".
_YEARS = re.compile(r"\(\s*([–.-]?)\s*\)\s*(\d{3,4})\s*-\s*(\d{3,4})")
_ONE_YEAR = re.compile(r'\((נולדה?|נפטרה?) ב\s*([–.-]?)\s*\)\s*"?(\d{3,4})"?-?')
# A year moved out of its bracket, as in "(נפטרה ב־1972 או )1973".
_YEAR_OUTSIDE = re.compile(r"(\([^()]*?)\s*\)(\d{3,4})(?=[\u05d0-\u05ea])")
# Years written the right way round but before their bracket: "– )1972-1884( .".
_YEARS_INSIDE_OUT = re.compile(r"([–-])\s*\)(\d{3,4})-(\d{3,4})\(\s*\.?")

# A prefix letter joined to a number with a dash, as in "ב-1906." or "ה-17,", which comes out
# as "ב .1906-" or "ה ,17-", or as "ב- .1896" when the dash stays put.
_PREFIXES = r"(?<![\u05d0-\u05ea\"'])([בהוכלמש]{1,3})"
_PREFIXED_NUMBER = re.compile(rf"{_PREFIXES} *([.,;:]?)(\d{{1,4}}) ?-")
_PREFIXED_NUMBER_DASH_FIRST = re.compile(rf"{_PREFIXES}- +([.,;:]?)(\d{{1,4}})")

# What ends a heading: a dash or a colon.
_HEADING_END = re.compile(r"\s*[–:-]\s*")
# A heading is the start of a paragraph: a few words, perhaps with a title after a comma and
# other names or years in brackets, before that end. A hyphen inside a word, as in "בן-דוד" or
# "תל-אביב", doesn't end it, so a dash needs a space on one side.
_HEADING = re.compile(
    r"^(?:(?:[^\s.;,()]+|\([^()]*\)) ?){1,8}?(?:, ?[^\s.;,()]+ ?)?(?:\([^()]*\) ?)*"
    r"(?=\s*[–:]|\s*-\s|(?<=\s)-)"
)

# A dash between words, written " - " but moved onto the word after, as in "ולאחר מכן -ארבע".
_DASH_BEFORE_WORD = re.compile(r"(?<=\S) -(?=[\u05d0-\u05ea])")

# When someone died, as in "נפטרה ב־1965".
_LIFETIME = re.compile(r"(?:נולדה?|נפטרה?) ב")

_FIRST_LETTER = re.compile("[\u05d0-\u05ea]")

_SPACES = re.compile(r"[ \t]+")


def pdf_text(pdf: Path) -> str:
    """The PDF's text in reading order, laid out as on the page."""
    return subprocess.run(
        ["pdftotext", "-layout", "-enc", "UTF-8", str(pdf), "-"],
        check=True,
        capture_output=True,
        text=True,
    ).stdout


def parse_since_2005(text: str) -> list[Entry]:
    """Read every entry from the PDF's text, in order.

    A paragraph that doesn't start with a heading carries on the entry before it: the rest of
    an entry that runs onto the next page, or its second paragraph.
    """
    entries: list[Entry] = []
    # The first paragraph is the document's title.
    for paragraph in _paragraphs(text)[1:]:
        paragraph = _tidy_numbers(paragraph)
        heading, body = _split_heading(paragraph)
        if heading is None and entries:
            last = entries.pop()
            entries.append(_with_text(last, f"{last.text} {tidy(body)}"))
            continue
        # A few headings are in quotes, like '"יהודה הצעיר"'.
        parsed = parse_heading((heading or "").strip('"'))
        # A wife's year of death, in a heading for a couple, isn't another name.
        other_names = [n for n in parsed.other_names if not _LIFETIME.match(n)]
        entries.append(
            Entry(
                name=parsed.name,
                other_names=other_names,
                street_type=parsed.street_type,
                born=parsed.born,
                died=parsed.died,
                see=None,
                text=tidy(body),
                letter=_first_letter(parsed.name),
                revision=None,
            )
        )
    return entries


def _paragraphs(text: str) -> list[str]:
    text = _DIRECTION_MARKS.sub("", text)
    text = _PAGE_NUMBER.sub("", text.replace("\f", "\n"))
    paragraphs = []
    for block in re.split(r"\n\s*\n", text):
        lines = [line.strip() for line in block.splitlines() if line.strip()]
        if lines:
            # A line that ends in a dash breaks a word like "תל-אביב" or "ב-1971".
            joined = "".join(
                line if i == 0 or lines[i - 1].endswith(("-", "־")) else f" {line}"
                for i, line in enumerate(lines)
            )
            paragraphs.append(_SPACES.sub(" ", joined).strip())
    return paragraphs


def _tidy_numbers(paragraph: str) -> str:
    paragraph = _YEARS.sub(lambda m: _after(f"({m.group(3)}–{m.group(2)})", m.group(1)), paragraph)
    paragraph = _ONE_YEAR.sub(
        lambda m: _after(f"({m.group(1)} ב־{m.group(3)})", m.group(2)), paragraph
    )
    paragraph = _YEARS_INSIDE_OUT.sub(
        lambda m: _after(f"({m.group(2)}–{m.group(3)})", m.group(1)), paragraph
    )
    paragraph = _YEAR_OUTSIDE.sub(r"\1 \2) ", paragraph)
    paragraph = _PREFIXED_NUMBER.sub(r"\1־\3\2 ", paragraph)
    paragraph = _PREFIXED_NUMBER_DASH_FIRST.sub(r"\1־\3\2 ", paragraph)
    paragraph = _DASH_BEFORE_WORD.sub(" – ", paragraph)
    return _SPACES.sub(" ", paragraph).strip()


def _after(years: str, mark: str) -> str:
    # Years with the mark that came after them: a full stop or comma straight after, a dash
    # with spaces round it.
    return f"{years}{mark} " if mark in ".," else f"{years} {mark} "


def _split_heading(paragraph: str) -> tuple[str | None, str]:
    heading = _HEADING.match(paragraph)
    if not heading:
        return None, paragraph
    end = _HEADING_END.match(paragraph, heading.end())
    if not end:
        return None, paragraph
    return heading.group(0).strip(), paragraph[end.end() :]


def _first_letter(name: str) -> str:
    letter = _FIRST_LETTER.search(name)
    return letter.group(0) if letter else name[:1]


def _with_text(entry: Entry, text: str) -> Entry:
    return Entry(**{**entry.__dict__, "text": text})
