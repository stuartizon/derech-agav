from pathlib import Path

import pytest

from derech_agav_pipeline.map.glyphs import BUFFER, build_glyphs, decode_glyphs, ranges_in_font

RUBIK_MEDIUM = Path(__file__).parents[2] / "app/src/main/res/font/rubik_medium.ttf"


@pytest.fixture(scope="module")
def glyphs_dir(tmp_path_factory: pytest.TempPathFactory) -> Path:
    out = tmp_path_factory.mktemp("glyphs")
    build_glyphs(RUBIK_MEDIUM, "Rubik-Medium", out)
    return out / "Rubik-Medium"


def test_covers_latin_and_hebrew_but_not_scripts_the_font_lacks() -> None:
    starts = ranges_in_font(RUBIK_MEDIUM)

    assert 0 in starts  # Basic Latin
    assert 1280 in starts  # Hebrew, U+0590 to U+05FF
    assert 19968 not in starts  # CJK


def test_writes_one_file_per_range(glyphs_dir: Path) -> None:
    names = {path.name for path in glyphs_dir.iterdir()}

    assert names == {f"{s}-{s + 255}.pbf" for s in ranges_in_font(RUBIK_MEDIUM)}


def test_a_file_holds_its_fontstack_and_range(glyphs_dir: Path) -> None:
    stack = decode_glyphs((glyphs_dir / "1280-1535.pbf").read_bytes())

    assert stack.name == "Rubik-Medium"
    assert stack.range == "1280-1535"
    assert all(1280 <= glyph.id <= 1535 for glyph in stack.glyphs)


def test_letters_are_signed_distance_fields_with_a_buffer(glyphs_dir: Path) -> None:
    latin = {g.id: g for g in decode_glyphs((glyphs_dir / "0-255.pbf").read_bytes()).glyphs}
    hebrew = {g.id: g for g in decode_glyphs((glyphs_dir / "1280-1535.pbf").read_bytes()).glyphs}

    for glyph in (latin[ord("A")], hebrew[ord("א")]):
        assert 10 <= glyph.width <= 20
        assert 10 <= glyph.height <= 20
        assert len(glyph.bitmap) == (glyph.width + 2 * BUFFER) * (glyph.height + 2 * BUFFER)
        # Values fall away outside the letter and rise above the edge value of 192 inside.
        assert min(glyph.bitmap) < 64
        assert max(glyph.bitmap) > 192
        assert 10 <= glyph.advance <= 20


def test_letters_sit_on_a_shared_baseline(glyphs_dir: Path) -> None:
    latin = {g.id: g for g in decode_glyphs((glyphs_dir / "0-255.pbf").read_bytes()).glyphs}

    # "x" and "A" both sit on the baseline, so their bottoms line up.
    x, a = latin[ord("x")], latin[ord("A")]
    assert x.top - x.height == pytest.approx(a.top - a.height, abs=1)
    # "p" hangs below it.
    p = latin[ord("p")]
    assert p.top - p.height < a.top - a.height - 3


def test_a_space_has_an_advance_but_no_bitmap(glyphs_dir: Path) -> None:
    latin = {g.id: g for g in decode_glyphs((glyphs_dir / "0-255.pbf").read_bytes()).glyphs}
    space = latin[ord(" ")]

    assert space.bitmap == b""
    assert (space.width, space.height) == (0, 0)
    assert space.advance > 0


def test_the_committed_glyphs_are_up_to_date(glyphs_dir: Path) -> None:
    committed = Path(__file__).parents[2] / "map-style/glyphs/Rubik-Medium"

    assert sorted(p.name for p in committed.iterdir()) == sorted(
        p.name for p in glyphs_dir.iterdir()
    )
    for path in glyphs_dir.iterdir():
        assert (committed / path.name).read_bytes() == path.read_bytes(), path.name
