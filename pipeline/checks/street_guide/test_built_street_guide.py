"""Checks on the real street guide, fetched from Wikisource and the PDF and parsed."""

import re

# Wiki markup, and the hidden direction marks pasted in from the PDF.
_LEFTOVERS = re.compile(
    r"\[\[|\]\]|\{\{|\}\}|'''|<|>|==|[\u200b-\u200f\u202a-\u202e\u2060\u2066-\u2069\ufeff]"
)


def test_has_the_whole_guide(entries: list[dict]) -> None:
    # The Wikisource copy has about 1,900 headings across its 22 letters.
    book = [entry for entry in entries if entry["revision"] is not None]
    assert 1800 < len(book) < 2100
    assert len({entry["letter"] for entry in book}) == 22


def test_has_the_streets_named_since_2005(entries: list[dict]) -> None:
    # The PDF has about 170 entries, after the book's, and updates a few of the book's.
    since_2005 = [entry for entry in entries if entry["revision"] is None]
    assert 150 < len(since_2005) < 200
    assert entries[-150:] == since_2005[-150:]


def test_every_entry_has_its_own_id(entries: list[dict]) -> None:
    ids = [entry["id"] for entry in entries]

    assert all(isinstance(id, int) and id > 0 for id in ids)
    assert len(set(ids)) == len(ids)


def test_every_entry_has_a_name(entries: list[dict]) -> None:
    assert [entry for entry in entries if not entry["name"]] == []


def test_every_entry_but_a_pointer_has_text(entries: list[dict]) -> None:
    assert [e["name"] for e in entries if not e["see"] and not e["text"]] == []


def test_no_markup_or_hidden_marks_are_left(entries: list[dict]) -> None:
    leftovers = []
    for entry in entries:
        values = [entry["name"], entry["text"], entry["see"] or "", *entry["other_names"]]
        for value in values:
            if found := _LEFTOVERS.search(value):
                around = ascii(value[max(0, found.start() - 20) : found.end() + 20])
                leftovers.append(f"{entry['name']}: {around}")
    assert not leftovers, "\n".join(leftovers)


def test_years_are_plausible(entries: list[dict]) -> None:
    for entry in entries:
        born, died = entry["born"] or 1, entry["died"] or 2026
        assert 0 < born < died <= 2026, entry["name"]


def test_well_known_entries(entries: list[dict]) -> None:
    by_name = {entry["name"]: entry for entry in entries}

    # Meir Dizengoff, the city's first mayor, in the tidy first half of the guide.
    dizengoff = by_name["דיזנגוף, מאיר"]
    assert (dizengoff["born"], dizengoff["died"]) == (1861, 1936)
    assert "אחוזת בית" in dizengoff["text"]

    # Eli Tavin, from the untidy second half, with another name in brackets.
    tavin = by_name["תבין, אלי"]
    assert tavin["other_names"] == ["עזר יעקב"]
    assert (tavin["born"], tavin["died"]) == (1919, 1994)
    assert tavin["text"].startswith('מפקד האצ"ל באירופה.')

    # Yefet, a street in Jaffa named after Noah's son, with no years.
    assert by_name["יֶפֶת"]["born"] is None

    # Dahlia Ravikovitch, the poet, from the PDF of the streets named since 2005.
    ravikovitch = by_name["רביקוביץ דליה"]
    assert (ravikovitch["born"], ravikovitch["died"]) == (1936, 2005)
    assert ravikovitch["text"].startswith("משוררת, סופרת ומתרגמת ישראלית.")

    # Lili Menachem, a one-line entry in the book, which the PDF tells in full.
    menachem = by_name["מנחם, לילי"]
    assert (menachem["revision"], menachem["born"]) == (None, 1918)
    assert menachem["text"].startswith("גננת ומורה, אשת ציבור.")


def test_text_is_tidy(entries: list[dict]) -> None:
    # The PDF copy put spaces on the wrong side of punctuation and numbers, wrote ranges of
    # years high to low, and editors added asides that link to Wikipedia.
    untidy = re.compile(r"\*(?! )| [,.;:](?=[^\s.])|־ \d|\d[\u05d0-\u05ea]|בויקיפדיה")
    found = []
    for entry in entries:
        for match in untidy.finditer(entry["text"]):
            around = entry["text"][max(0, match.start() - 20) : match.end() + 20]
            found.append(f"{entry['name']}: {ascii(around)}")
    for entry in entries:
        for start, end in re.findall(r"(?<!\d)(\d{4})\s*[–-]\s*(\d{4})(?!\d)", entry["text"]):
            if int(start) > int(end):
                found.append(f"{entry['name']}: {start}–{end}")
    # A few are too jumbled to fix by rule, like "תשל"ז ,1977־חתן".
    assert len(found) <= 5, "\n".join(found)


def test_see_above_entries_are_pointers(entries: list[dict]) -> None:
    assert [e["name"] for e in entries if re.fullmatch(r"רא[וה] לעיל\.?", e["text"])] == []


def test_names_leave_out_when_people_lived(entries: list[dict]) -> None:
    when = re.compile(r"המאה ה|נולד ב|נפטר ב")
    names = [n for e in entries for n in [e["name"], *e["other_names"]] if when.search(n)]
    assert names == []


def test_no_text_is_only_a_pointer(entries: list[dict]) -> None:
    assert [e["name"] for e in entries if re.match(r"\*?\s*רא[וה] ", e["text"])] == []


def test_no_pointer_lines_are_left_in_the_text(entries: list[dict]) -> None:
    pointer = re.compile(r"(?:^|\n|[.:] )[^.\n]{2,60} [–-] רא[וה] [^.\n]{2,60}(?:\n|$)")
    assert [e["name"] for e in entries if pointer.search(e["text"])] == []
