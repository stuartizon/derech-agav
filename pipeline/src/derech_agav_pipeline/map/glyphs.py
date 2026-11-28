"""Build the map's label glyphs: signed distance fields in MapLibre's glyph format.

MapLibre draws labels from pre-rendered glyphs, fetched in files of 256 code
points each. Offline, those files have to ship in the app. Each glyph is a
signed distance field, made the same way as Mapbox's tiny-sdf: FreeType renders
the glyph at 24 px, then a Euclidean distance transform measures how far each
pixel is from the glyph's edge. 192 is the edge, and each pixel of distance is
32 levels. (FreeType's own SDF renderer was tried first, but it breaks on
Rubik's overlapping contours.)
"""

from dataclasses import dataclass, field
from pathlib import Path

# Each glyph bitmap has this many pixels of padding on every side, as MapLibre expects.
BUFFER = 3
FONT_SIZE = 24
RANGE_SIZE = 256


@dataclass
class Glyph:
    id: int
    width: int
    height: int
    left: int
    top: int
    advance: int
    bitmap: bytes = b""


@dataclass
class Fontstack:
    name: str
    range: str
    glyphs: list[Glyph] = field(default_factory=list)


def ranges_in_font(font_path: Path) -> list[int]:
    raise NotImplementedError


def build_glyphs(font_path: Path, fontstack: str, out_dir: Path) -> None:
    raise NotImplementedError


def decode_glyphs(data: bytes) -> Fontstack:
    raise NotImplementedError
