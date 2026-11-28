"""Build the map's label glyphs: signed distance fields in MapLibre's glyph format.

MapLibre draws labels from pre-rendered glyphs, fetched in files of 256 code
points each. Offline, those files have to ship in the app. Each glyph is a
signed distance field, made the same way as Mapbox's tiny-sdf: FreeType renders
the glyph at 24 px, then a Euclidean distance transform measures how far each
pixel is from the glyph's edge. 192 is the edge, and each pixel of distance is
32 levels. (FreeType's own SDF renderer was tried first, but it breaks on
Rubik's overlapping contours.)
"""

import math
from dataclasses import dataclass, field
from pathlib import Path

import freetype

# Each glyph bitmap has this many pixels of padding on every side, as MapLibre expects.
BUFFER = 3
FONT_SIZE = 24
RANGE_SIZE = 256
_RADIUS = 8
_CUTOFF = 0.25
_INF = 1e20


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
    """The start of each 256 code point range that the font has any glyphs in."""
    return sorted({code // RANGE_SIZE * RANGE_SIZE for code in _code_points(font_path)})


def build_glyphs(font_path: Path, fontstack: str, out_dir: Path) -> None:
    """Write `out_dir/<fontstack>/<start>-<end>.pbf` for every range in the font."""
    face = freetype.Face(str(font_path))
    face.set_char_size(FONT_SIZE * 64)
    ascender = round(face.size.ascender / 64)
    codes = _code_points(font_path)

    stack_dir = out_dir / fontstack
    stack_dir.mkdir(parents=True, exist_ok=True)
    for start in ranges_in_font(font_path):
        end = start + RANGE_SIZE - 1
        stack = Fontstack(name=fontstack, range=f"{start}-{end}")
        for code in sorted(c for c in codes if start <= c <= end):
            stack.glyphs.append(_render(face, code, ascender))
        (stack_dir / f"{start}-{end}.pbf").write_bytes(encode_glyphs(stack))


def _code_points(font_path: Path) -> set[int]:
    face = freetype.Face(str(font_path))
    return {code for code, index in face.get_chars() if index}


def _render(face: freetype.Face, code: int, ascender: int) -> Glyph:
    face.load_char(code, freetype.FT_LOAD_DEFAULT)  # pyright: ignore[reportAttributeAccessIssue]
    slot = face.glyph
    advance = round(slot.advance.x / 64)
    if slot.outline.n_points == 0:
        return Glyph(id=code, width=0, height=0, left=0, top=-ascender, advance=advance)

    face.load_char(code, freetype.FT_LOAD_RENDER)  # pyright: ignore[reportAttributeAccessIssue]
    bitmap = slot.bitmap
    width, height = bitmap.width, bitmap.rows
    alpha = [
        [bitmap.buffer[row * bitmap.pitch + col] / 255 for col in range(width)]
        for row in range(height)
    ]
    return Glyph(
        id=code,
        width=width,
        height=height,
        left=slot.bitmap_left,
        top=slot.bitmap_top - ascender,
        advance=advance,
        bitmap=_sdf(alpha, width, height),
    )


def _sdf(alpha: list[list[float]], width: int, height: int) -> bytes:
    """A signed distance field of an anti-aliased bitmap, padded by BUFFER pixels."""
    w, h = width + 2 * BUFFER, height + 2 * BUFFER
    outer = [[_INF] * w for _ in range(h)]
    inner = [[0.0] * w for _ in range(h)]
    for row in range(height):
        for col in range(width):
            a = alpha[row][col]
            if a == 0:
                continue
            r, c = row + BUFFER, col + BUFFER
            if a == 1:
                outer[r][c], inner[r][c] = 0.0, _INF
            else:
                d = 0.5 - a
                outer[r][c] = d * d if d > 0 else 0.0
                inner[r][c] = d * d if d < 0 else 0.0
    _edt(outer, w, h)
    _edt(inner, w, h)
    pixels = bytearray()
    for r in range(h):
        for c in range(w):
            d = math.sqrt(outer[r][c]) - math.sqrt(inner[r][c])
            pixels.append(max(0, min(255, round(255 - 255 * (d / _RADIUS + _CUTOFF)))))
    return bytes(pixels)


def _edt(grid: list[list[float]], w: int, h: int) -> None:
    """Squared Euclidean distance transform in place (Felzenszwalb and Huttenlocher)."""
    for c in range(w):
        column = _edt_1d([grid[r][c] for r in range(h)])
        for r in range(h):
            grid[r][c] = column[r]
    for r in range(h):
        grid[r] = _edt_1d(grid[r])


def _edt_1d(f: list[float]) -> list[float]:
    n = len(f)
    v = [0] * n
    z = [0.0] * (n + 1)
    k = 0
    z[0], z[1] = -_INF, _INF
    for q in range(1, n):
        s = (f[q] + q * q - f[v[k]] - v[k] * v[k]) / (2 * q - 2 * v[k])
        while s <= z[k]:
            k -= 1
            s = (f[q] + q * q - f[v[k]] - v[k] * v[k]) / (2 * q - 2 * v[k])
        k += 1
        v[k] = q
        z[k] = s
        z[k + 1] = _INF
    out = [0.0] * n
    k = 0
    for q in range(n):
        while z[k + 1] < q:
            k += 1
        r = v[k]
        out[q] = (q - r) * (q - r) + f[r]
    return out


# MapLibre's glyphs.proto, encoded by hand: it's three small messages.
#   glyphs { repeated fontstack stacks = 1; }
#   fontstack { string name = 1; string range = 2; repeated glyph glyphs = 3; }
#   glyph { uint32 id = 1; bytes bitmap = 2; uint32 width = 3; uint32 height = 4;
#           sint32 left = 5; sint32 top = 6; uint32 advance = 7; }


def encode_glyphs(stack: Fontstack) -> bytes:
    body = _string(1, stack.name) + _string(2, stack.range)
    for glyph in stack.glyphs:
        body += _bytes(3, _encode_glyph(glyph))
    return _bytes(1, body)


def _encode_glyph(glyph: Glyph) -> bytes:
    data = _uint(1, glyph.id)
    if glyph.bitmap:
        data += _bytes(2, glyph.bitmap)
    data += _uint(3, glyph.width) + _uint(4, glyph.height)
    data += _uint(5, _zigzag(glyph.left)) + _uint(6, _zigzag(glyph.top))
    return data + _uint(7, glyph.advance)


def decode_glyphs(data: bytes) -> Fontstack:
    """Decode a glyph file with a single fontstack."""
    stacks = [value for number, value in _fields(data) if number == 1]
    assert len(stacks) == 1 and isinstance(stacks[0], bytes)
    stack = Fontstack(name="", range="")
    for number, value in _fields(stacks[0]):
        if number == 1 and isinstance(value, bytes):
            stack.name = value.decode()
        elif number == 2 and isinstance(value, bytes):
            stack.range = value.decode()
        elif number == 3 and isinstance(value, bytes):
            stack.glyphs.append(_decode_glyph(value))
    return stack


def _decode_glyph(data: bytes) -> Glyph:
    values: dict[int, int | bytes] = dict(_fields(data))

    def number(key: int) -> int:
        value = values.get(key, 0)
        assert isinstance(value, int)
        return value

    bitmap = values.get(2, b"")
    assert isinstance(bitmap, bytes)
    return Glyph(
        id=number(1),
        width=number(3),
        height=number(4),
        left=_unzigzag(number(5)),
        top=_unzigzag(number(6)),
        advance=number(7),
        bitmap=bitmap,
    )


def _varint(value: int) -> bytes:
    out = bytearray()
    while True:
        byte = value & 0x7F
        value >>= 7
        if value:
            out.append(byte | 0x80)
        else:
            out.append(byte)
            return bytes(out)


def _uint(number: int, value: int) -> bytes:
    return _varint(number << 3) + _varint(value)


def _bytes(number: int, value: bytes) -> bytes:
    return _varint(number << 3 | 2) + _varint(len(value)) + value


def _string(number: int, value: str) -> bytes:
    return _bytes(number, value.encode())


def _zigzag(value: int) -> int:
    return value << 1 if value >= 0 else (-value << 1) - 1


def _unzigzag(value: int) -> int:
    return value >> 1 if not value & 1 else -((value + 1) >> 1)


def _fields(data: bytes) -> list[tuple[int, int | bytes]]:
    fields: list[tuple[int, int | bytes]] = []
    pos = 0

    def read_varint() -> int:
        nonlocal pos
        result = shift = 0
        while True:
            byte = data[pos]
            pos += 1
            result |= (byte & 0x7F) << shift
            shift += 7
            if not byte & 0x80:
                return result

    while pos < len(data):
        key = read_varint()
        number, wire_type = key >> 3, key & 7
        if wire_type == 0:
            fields.append((number, read_varint()))
        elif wire_type == 2:
            length = read_varint()
            fields.append((number, data[pos : pos + length]))
            pos += length
        else:
            raise ValueError(f"unexpected protobuf wire type {wire_type}")
    return fields
