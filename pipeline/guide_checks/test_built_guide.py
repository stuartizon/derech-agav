"""Checks on the real street guide, fetched from Wikisource and parsed."""

import re

# Wiki markup, and the hidden direction marks pasted in from the PDF.
_LEFTOVERS = re.compile(
    r"\[\[|\]\]|\{\{|\}\}|'''|<|>|==|[\u200b-\u200f\u202a-\u202e\u2060\u2066-\u2069\ufeff]"
)


def test_has_the_whole_guide(entries: list[dict]) -> None:
    # The Wikisource copy has about 1,900 headings across its 22 letters.
    assert 1800 < len(entries) < 2100
    assert len({entry["letter"] for entry in entries}) == 22


def test_every_entry_has_a_name(entries: list[dict]) -> None:
    assert [entry["heading"] for entry in entries if not entry["name"]] == []


def test_every_entry_but_a_pointer_has_text(entries: list[dict]) -> None:
    assert [e["heading"] for e in entries if not e["see"] and not e["text"]] == []


def test_no_markup_or_hidden_marks_are_left(entries: list[dict]) -> None:
    for entry in entries:
        for field in ("name", "text", "see", *range(len(entry["other_names"]))):
            value = entry["other_names"][field] if isinstance(field, int) else entry[field]
            if value and _LEFTOVERS.search(value):
                found = _LEFTOVERS.search(value)
                assert found
                around = ascii(value[max(0, found.start() - 20) : found.end() + 20])
                raise AssertionError(f"{entry['heading']}: {field} has markup: {around}")


def test_years_are_plausible(entries: list[dict]) -> None:
    for entry in entries:
        if entry["born"] is not None:
            assert 0 < entry["born"] < entry["died"] <= 2026, entry["heading"]


def test_well_known_entries(entries: list[dict]) -> None:
    by_name = {entry["name"]: entry for entry in entries}

    # Meir Dizengoff, the city's first mayor, in the tidy first half of the guide.
    dizengoff = by_name["דיזנגוף, מאיר"]
    assert (dizengoff["born"], dizengoff["died"]) == (1861, 1936)
    assert "אחוזת בית*" in dizengoff["text"]

    # Eli Tavin, from the untidy second half, with another name in brackets.
    tavin = by_name["תבין, אלי"]
    assert tavin["other_names"] == ["עזר יעקב"]
    assert (tavin["born"], tavin["died"]) == (1919, 1994)
    assert tavin["text"].startswith('מפקד האצ"ל* באירופה.')

    # Yefet, a street in Jaffa named after Noah's son, with no years.
    assert by_name["יֶפֶת"]["born"] is None
