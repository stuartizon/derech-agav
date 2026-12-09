"""Parse the street guide's wiki text into entries.

Each page of the guide on Wikisource is one letter, with one `== heading ==` per entry:
a street, or the person, place or idea it's named after. Letters נ to ת were pasted in
from the PDF without tidying, so they're full of hidden direction marks and their
brackets and commas are jumbled, and headings are written three ways across the guide.
"""

import re
from dataclasses import dataclass, field

# Invisible marks that set the direction of text: left-to-right and right-to-left marks,
# embeddings, overrides and isolates. The PDF copy is full of them. Zero-width spaces,
# joiners and byte order marks go too.
_DIRECTION_MARKS = re.compile("[\u200b-\u200f\u202a-\u202e\u2060\u2066-\u2069\ufeff]")

# Templates whose content is a note for Wikisource's editors or readers, not the guide's text.
_DROPPED_TEMPLATES = frozenset({"הערה", "עוגן", "להשלים", "רשיון CC by", "Webarchive", "כ"})

# Templates for a quotation, with an optional source.
_QUOTE_TEMPLATES = frozenset({"ציטוטון", "ציטוט"})

# The innermost template, with no template inside it.
_TEMPLATE = re.compile(r"\{\{([^{}]*)\}\}")
# An internal link, [[target]] or [[target|label]].
# The label can hold brackets of its own, as in [[...|רבי פנחס [בן יאיר]]].
_LINK = re.compile(r"\[\[([^\[\]|]*)(?:\|((?:[^\[\]]|\[[^\[\]]*\])*))?\]\]")
# An external link, [url] or [url label].
_EXTERNAL_LINK = re.compile(r"\[(?:https?:)?//[^\s\]]+(?: ([^\]]*))?\]")
_TAG = re.compile(r"<[^>]*>")
# Asides that Wikisource's editors added, linking to Wikipedia: a line like
# "בויקיפדיה עברי :[[w:...]]", or a bracketed link like "([[w:...|... בויקיפדיה]])".
_WIKIPEDIA_LINE = re.compile(r"^[^\n]*בויקיפדיה עברי\s*:\s*\[\[w:[^\]]*\]\][^\n]*\n?", re.MULTILINE)
_WIKIPEDIA_ASIDE = re.compile(r"\s*\(\s*\[\[w:[^\]]*\]\]\s*\)")
# ...or one without a link, like "(על ספר זהב בויקיפדיה)".
_WIKIPEDIA_MENTION = re.compile(r"\s*\([^()\n]*בויקיפדיה\)")
_UNCLOSED = re.compile(r"\[\[|\]\]|\{\{(?:[^{}|\n]*\|)?|\}\}")
_NOTE = "{{הערה"

# Words a heading uses in brackets to say what kind of street it is, as in "נוה צדק [סמטה]".
STREET_TYPES = frozenset(
    {
        "סמטה",
        "שדרות",
        "שדרה",
        "דרך",
        "כיכר",
        "ככר",
        "שביל",
        "כביש",
        "מבוא",
        "רציף",
        "משעול",
        "גן",
        "נתיב",
        "רחוב",
        "טיילת",
    }
)

# Line breaks other than a newline, like Unicode's line separator.
_NEWLINES = re.compile("\r\n|[\r\v\f\x1c-\x1e\x85\u2028\u2029]")
# A heading at the start of a line, perhaps after an anchor template like {{עוגן|...}}.
# A few have their text straight after them on the line, and one has lost its closing "==".
_HEADING = re.compile(
    r"^(?:[^\S\n]|\{\{[^{}\n]*\}\})*==([^=\n][^\n]*?)(?:==[^\n]*?|$)", re.MULTILINE
)
# A heading that points to another entry: "Name – see [[...|Other]]".
_SEE = re.compile(r"\s*[-–—]*\s*\bראו\b\s*")
# A span of years, written either way round once the direction marks are gone.
_YEARS = re.compile(r"(\d{3,4})\s*[-–]\s*(\d{3,4})")
# When someone lived, as a century ("המאה ה־17", perhaps "לפנה"ס"), or the year they were born
# or died ("נולד ב־1924"). The later pages jumble the brackets, as in "(המאה ה־(17".
_CENTURY = re.compile(r'\(?\s*המאה ה[־–-]\s*\(?\s*\d+\s*\)?(?:\s*(?:לפנה"ס|לסה"נ|לספירה))?\s*\)?')
_BORN_OR_DIED = re.compile(r"\(?\s*(נולד|נפטר) ב[־–-]\s*\(?\s*(\d+)\s*\)?")
# The whole text of an entry that refers back to the one before: "see above".
# Bracketed notes on when someone lived that the patterns above don't catch, like
# "המאה הראשונה לפנה"ס" or "נולד במאה ה־3, נפטר במאה ה־4".
_LIFETIME_NOTE = re.compile(r"המאה ה|במאה ה|נולד ב|נפטר ב")
_SEE_ABOVE = re.compile(r"רא[וה] לעיל\.?")
# A heading the PDF copy lost its "==" from, that points to another entry, on a line of its
# own in the text: "בחור אליהו – ראו אליהו בחור". A sentence saying "see below" isn't one,
# and nor is a sentence that wraps onto the line, after a line ending in a comma.
_POINTER_LINE = re.compile(
    r"(?<!,\n)^(?!=)((?:[^\s.=]+ ){0,4}[^\s.=]+) +[–-] +"
    r"(רא[וה] (?!בהמשך|להלן|לעיל)[^\n.;]{2,60}?)\.?[ \t]*$",
    re.MULTILINE,
)
# A list of pointers that wraps onto a pointer line: "המלך אלברט, המלך חירם,\nהמלך כורש –
# ראו אלברט, חירם, כורש". Each name has an entry of its own, so the list is left out.
_POINTER_LIST = re.compile(
    r"^(?!=)[^\n.=]{2,80},\n[^\n.=]{2,40} +[–-] +רא[וה] [^\n.;]{2,60}?\.?[ \t]*$",
    re.MULTILINE,
)
# An entry whose whole text points to another: "ראו שמעון בן זומא".
_ONLY_SEE = re.compile(r"\*?\s*רא[וה] ([^\n]{2,80}?)\.?")
# Bracketed text, which may have lost its closing bracket at the end of the heading.
_BRACKETS = re.compile(r"\[([^\[\]]*)(?:\]|$)")
# A word with a closing bracket but no opening one, as in "(1950-1870שדרות]".
_HALF_BRACKETED = re.compile(r"([^\s\[\]()]+)\]")
_PARENTHESES = re.compile(r"\(([^()]*)(?:\)|$)")
_COMMAS = re.compile(r"\s*(?:,\s*)+")
_SPACES = re.compile(r"[ \t]+")

# A "*" after a word marks it as having an entry of its own. A "*" at the start of a line is
# a bullet, and stays.
_CROSS_REFERENCE = re.compile(r"(?<=\S)\*")
# The PDF copy of the later pages moved spaces and punctuation to the wrong side of a number,
# as in "ב־ 1947ברח", "ב־ ,1954לא" or "עד .1925כונה" for "ב־1947 ברח", "ב־1954, לא" and
# "עד 1925. כונה". A maqaf is sometimes an en dash there.
_NUMBER = r"(\d(?:[\d,–-]*\d)?)"
_AFTER_NUMBER = r"(?=[\u05d0-\u05ea]|\s|$)"
_NUMBER_AFTER_MAQAF = re.compile(rf"(?<=[\u05d0-\u05ea])([־–]) ([,.;:]?){_NUMBER}{_AFTER_NUMBER}")
_SPACE_AFTER_MAQAF = re.compile(r"(?<=[\u05d0-\u05ea])([־–]) (?=\d)")
_NUMBER_AFTER_PUNCTUATION = re.compile(rf" ([,.;:]){_NUMBER}{_AFTER_NUMBER}")
_NUMBER_BEFORE_WORD = re.compile(r"(\d)(?=[\u05d0-\u05ea])")
# ...and a space to before a comma, full stop, colon or semicolon, as in "הידוע" ,מוכר".
# An ellipsis, as at the start of a quotation, stays.
_SPACE_BEFORE_PUNCTUATION = re.compile(r" ([,.;:])(?=[^\s.,;:\d])")
# Ranges of years are written high to low, as in "1914–1880".
_YEAR_RANGE = re.compile(r"(?<!\d)(\d{4})(\s*[–-]\s*)(\d{4})(?!\d)")

# The heading of the footnotes Wikisource adds at the end of some pages.
_FOOTNOTES = "הערות שוליים"


@dataclass(frozen=True)
class Heading:
    """What an entry's heading says: who or what it is, and the years they lived."""

    name: str
    other_names: list[str] = field(default_factory=list)
    street_type: str | None = None
    born: int | None = None
    died: int | None = None
    see: str | None = None


@dataclass(frozen=True)
class Entry:
    """One entry in the guide, with the page revision it came from."""

    name: str
    other_names: list[str]
    street_type: str | None
    born: int | None
    died: int | None
    see: str | None
    text: str
    letter: str
    revision: int | None


def clean_wikitext(wikitext: str) -> str:
    """Turn wiki text into plain text, in paragraphs separated by blank lines."""
    text = _DIRECTION_MARKS.sub("", wikitext)
    text = _TAG.sub("", text)
    text = _WIKIPEDIA_LINE.sub("", text)
    text = _WIKIPEDIA_ASIDE.sub("", text)
    text = _LINK.sub(lambda m: m.group(2) if m.group(2) is not None else m.group(1), text)
    text = _EXTERNAL_LINK.sub(lambda m: m.group(1) or "", text)
    text = _WIKIPEDIA_MENTION.sub("", text)
    # Templates can hold templates, so replace the innermost ones until none are left.
    while True:
        text, count = _TEMPLATE.subn(lambda m: _template(m.group(1)), text)
        if not count:
            break
    # Whatever markup is left is a link or template that was never closed.
    text = _UNCLOSED.sub("", text.replace("'''", ""))
    paragraphs = re.split(r"\n\s*\n", text)
    lines = (tidy(_join_lines(p)) for p in paragraphs)
    return "\n\n".join(_SPACES.sub(" ", line) for line in lines if line)


def parse_heading(wikitext: str) -> Heading:
    """Read a heading's name, other names, street type, years, and the entry it points to."""
    text = clean_wikitext(wikitext).replace("\n", " ")

    see = None
    parts = _SEE.split(text, maxsplit=1)
    if len(parts) == 2:
        text, see = parts[0], parts[1].strip(" –—-") or None

    born = died = None
    years = _YEARS.search(text)
    if years:
        born, died = sorted((int(years.group(1)), int(years.group(2))))
        text = _YEARS.sub(" ", text)
    text = _CENTURY.sub(" ", text)
    # A short number is a day of the month, not a year.
    for match in _BORN_OR_DIED.finditer(text):
        if int(match.group(2)) < 100:
            continue
        if match.group(1) == "נולד":
            born = born or int(match.group(2))
        else:
            died = died or int(match.group(2))
    text = _BORN_OR_DIED.sub(" ", text)

    other_names: list[str] = []
    street_type = None

    def bracketed(match: re.Match[str]) -> str:
        nonlocal street_type
        content = match.group(1).strip()
        if content in STREET_TYPES:
            street_type = content
        elif content and not _LIFETIME_NOTE.search(content):
            other_names.append(content)
        return " "

    text = _BRACKETS.sub(bracketed, text)
    text = _HALF_BRACKETED.sub(bracketed, text)
    text = _PARENTHESES.sub(bracketed, text)
    text = re.sub(r"[\[\]()]", " ", text)

    text = _COMMAS.sub(", ", text)
    name = _SPACES.sub(" ", text).strip(" ,–—-")
    return Heading(name, other_names, street_type, born, died, see)


def parse_page(wikitext: str, letter: str, revision: int) -> list[Entry]:
    """Read every entry on one letter's page, in order."""
    # Hidden marks can come before a heading's "==", some lines end in other line breaks than
    # a newline, and some headings hold notes over several lines, so those go first.
    wikitext = _drop_notes(_DIRECTION_MARKS.sub("", _NEWLINES.sub("\n", wikitext)))
    wikitext = _POINTER_LIST.sub("", wikitext)
    wikitext = _POINTER_LINE.sub(r"== \1 – \2 ==", wikitext)
    parts = _HEADING.split(wikitext)
    entries = []
    seen: set[str] = set()
    # Text before the first heading is Wikisource's banners, so it's skipped.
    pending = list(zip(parts[1::2], parts[2::2], strict=True))
    while pending:
        raw_heading, body = pending.pop(0)
        heading_text = _DIRECTION_MARKS.sub("", raw_heading).strip()
        if heading_text == _FOOTNOTES:
            continue
        heading = parse_heading(heading_text)
        if heading.see and (lost := _lost_entry(heading.name, body)):
            # A pointer has no text, so text after it is an entry whose heading was lost.
            pending.insert(0, lost)
            body = ""
        text = clean_wikitext(body)
        see = heading.see
        if _SEE_ABOVE.fullmatch(text) and entries:
            # "See above": told under the last entry with text, often the street an alley
            # is named with.
            text, see = "", next((e.name for e in reversed(entries) if e.text), None)
        elif not see and (only_see := _ONLY_SEE.fullmatch(text)):
            text, see = "", only_see.group(1).strip()
        if not text and not see:
            # A heading with no text is a stray copy of an entry on the page, or an alley
            # or square whose story is told under the street it's named with.
            if heading_text in seen:
                continue
            if heading.street_type:
                see = heading.name
        seen.add(heading_text)
        entries.append(
            Entry(
                name=heading.name,
                other_names=heading.other_names,
                street_type=heading.street_type,
                born=heading.born,
                died=heading.died,
                see=see,
                text=text,
                letter=letter,
                revision=revision,
            )
        )
    return entries


def _lost_entry(name: str, body: str) -> tuple[str, str] | None:
    # The heading and text of an entry that follows a pointer without a heading of its own.
    # The PDF copy sometimes repeats the pointer's name on the line after it.
    lines = [line for line in body.strip().splitlines()]
    if lines and clean_wikitext(lines[0]) == name:
        lines = lines[1:]
    if not clean_wikitext("\n".join(lines)):
        return None
    return lines[0], "\n".join(lines[1:])


def _drop_notes(wikitext: str) -> str:
    # Editors' notes, {{הערה|...}}, can hold templates and run over several lines, so each
    # is matched up to its own closing braces. A note that's never closed is left for
    # clean_wikitext to tidy.
    out = []
    i = 0
    while (start := wikitext.find(_NOTE, i)) != -1:
        depth, j = 0, start
        while j < len(wikitext):
            if wikitext.startswith("{{", j):
                depth, j = depth + 1, j + 2
            elif wikitext.startswith("}}", j):
                depth, j = depth - 1, j + 2
                if depth == 0:
                    break
            else:
                j += 1
        if depth:
            break
        out.append(wikitext[i:start])
        i = j
    out.append(wikitext[i:])
    return "".join(out)


def _join_lines(paragraph: str) -> str:
    # Lines break where they did in the PDF, sometimes straight after a maqaf (־), as in
    # "ב־" then "1905", which joins up without a space.
    lines = [line.strip() for line in paragraph.splitlines() if line.strip()]
    return "".join(
        line if i == 0 or lines[i - 1].endswith("־") else f" {line}" for i, line in enumerate(lines)
    )


def tidy(text: str) -> str:
    text = _CROSS_REFERENCE.sub("", text)
    text = _NUMBER_AFTER_MAQAF.sub(r"\1\3\2 ", text)
    text = _SPACE_AFTER_MAQAF.sub(r"\1", text)
    text = _NUMBER_AFTER_PUNCTUATION.sub(r" \2\1 ", text)
    text = _NUMBER_BEFORE_WORD.sub(r"\1 ", text)
    text = _SPACE_BEFORE_PUNCTUATION.sub(r"\1 ", text)
    return _YEAR_RANGE.sub(_in_order, text).strip()


def _in_order(match: re.Match[str]) -> str:
    start, dash, end = match.groups()
    return f"{end}{dash}{start}" if int(start) > int(end) else match.group(0)


def _template(content: str) -> str:
    name, *args = content.split("|")
    name = name.strip()
    positional = [arg.strip() for arg in args if "=" not in arg]
    if name == "ש":
        return "\n\n"
    if name in _DROPPED_TEMPLATES:
        return ""
    if name in _QUOTE_TEMPLATES and positional:
        quote = f'"{positional[0]}"'
        return f"{quote} ({positional[1]})" if len(positional) > 1 and positional[1] else quote
    # Formatting templates, like {{הק|text}} or {{מח|link|shown}}, show their last argument.
    return positional[-1] if positional else ""
