"""Add a photo as a story's image: cropped square, and listed with its credit.

Each finished image is on R2 twice, as WebPs named by their SHA-256: the original, which is kept,
and a smaller file, which the app shows. The images file gives both hashes by the story's number,
with where the image came from and whom to credit. The photo it was cropped from isn't kept.
"""

import hashlib
import json
import re
from collections.abc import Callable
from pathlib import Path

from .crop import square_image, to_webp

# The original is only kept, to go back to or make another file from. The app downloads every
# image, so its files are about half the size, and look the same on a phone.
ORIGINAL_QUALITY = 82
SMALL_QUALITY = 50


class ImageError(Exception):
    """A photo can't be used: there's no such story or part, or its credit won't do."""


def usable(licence: str | None) -> bool:
    """Whether a licence, as Commons names it, lets the app show an image, cropped, with a
    credit."""
    name = (licence or "").lower().replace("-", " ")
    if re.search(r"\b(nc|nd)\b", name):
        return False
    return name.startswith(
        (
            "public domain",
            "pd",
            "cc0",
            "cc by",
            "no restrictions",
            "attribution",
        )
    )


def add_image(
    story: str,
    photo: bytes,
    credit: dict[str, str],
    stories: list[dict],
    images_path: Path,
    copies: Path,
    part: tuple[float, float, float, float] | None = None,
    caption: str | None = None,
    *,
    upload: Callable[[str, bytes], None],
) -> Path:
    """Crop the photo as the story's image, in place of any it had, save a copy in `copies` to
    look at, `upload` its original and the smaller file the app shows, each under its SHA-256,
    such as a1b2.webp, and list both hashes and its credit (`source`, `author` and `licence`) in
    the images file, with its `caption`, a few words on what it shows, if given. A caption the old
    image had goes with it.
    Returns the copy's path. An image painted for the app has an empty credit.

    It's cropped around the face, if it has one, unless a `part` is chosen (see square_image).
    """
    order = [str(s["id"]) for s in stories]
    if story not in order:
        raise ImageError(f"There's no story {story}")
    if credit:
        missing = [name for name in ("source", "author", "licence") if name not in credit]
        if missing:
            raise ImageError(f"A photo's credit needs its {' and '.join(missing)}")
        if not usable(credit["licence"]):
            raise ImageError(f"Licence can't be met: {credit['licence']}")
    if part and not _inside(part):
        raise ImageError(f"The part isn't inside the photo: {part}")
    # A part is chosen to frame who or what the story is about, so no face is looked for.
    image = square_image(photo, faces=part is None, part=part)
    original, small = to_webp(image, ORIGINAL_QUALITY), to_webp(image, SMALL_QUALITY)
    copies.mkdir(parents=True, exist_ok=True)
    path = copies / f"{story}.webp"
    path.write_bytes(small)
    # Before it's listed, so the list never has an image that isn't there.
    hashes = {
        name: hashlib.sha256(webp).hexdigest()
        for name, webp in (("sha256", original), ("small_sha256", small))
    }
    upload(f"{hashes['sha256']}.webp", original)
    upload(f"{hashes['small_sha256']}.webp", small)
    images = json.loads(images_path.read_text())["images"]
    images[story] = hashes | credit | ({"caption": caption} if caption else {})
    ordered = {key: images[key] for key in sorted(images, key=int)}
    images_path.write_text(json.dumps({"images": ordered}, ensure_ascii=False, indent=2) + "\n")
    return path


def _inside(part: tuple[float, float, float, float]) -> bool:
    left, top, width, height = part
    return min(left, top) >= 0 and min(width, height) > 0 and max(left + width, top + height) <= 1
