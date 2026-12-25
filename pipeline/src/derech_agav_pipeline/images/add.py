"""Add a photo as a story's picture: cropped square, and listed with its credit.

Each finished picture is on R2, a WebP named by its SHA-256, and the images file gives that hash by
the story's number, with where the picture came from and whom to credit. The photo it was cropped
from isn't kept.
"""

import hashlib
import json
import re
from collections.abc import Callable
from pathlib import Path

from .crop import square_picture


class ImageError(Exception):
    """A photo can't be used: there's no such story or part, or its licence can't be met."""


def usable(licence: str | None) -> bool:
    """Whether a licence, as Commons names it, lets the app show a picture, cropped, with a
    credit. A portrait we made ourselves has "made with Gemini" in place of a licence."""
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
            "made with gemini",
        )
    )


def add_image(
    story: str,
    photo: bytes,
    credit: dict[str, str],
    stories: list[dict],
    images_path: Path,
    pictures: Path,
    part: tuple[float, float, float, float] | None = None,
    caption: str | None = None,
    *,
    upload: Callable[[str, bytes], None],
) -> Path:
    """Crop the photo as the story's picture, in place of any it had, save a copy in `pictures` to
    look at, `upload` it under its SHA-256, such as a1b2.webp, and list the
    SHA-256 and credit (`source`, `author` and `licence`) in the images file, with its `caption`, a
    few words on what it shows, if given. A caption the old picture had goes with it.
    Returns the picture's path. Only a portrait made with Gemini has no source, since it didn't come
    from anywhere.

    It's cropped around the face, if it has one, unless a `part` is chosen (see square_picture).
    """
    order = [str(s["id"]) for s in stories]
    if story not in order:
        raise ImageError(f"There's no story {story}")
    if not usable(credit["licence"]):
        raise ImageError(f"Licence can't be met: {credit['licence']}")
    if "source" not in credit and credit["licence"] != "made with Gemini":
        raise ImageError("A photo needs a source, a link to where it came from")
    if part and not _inside(part):
        raise ImageError(f"The part isn't inside the photo: {part}")
    # A part is chosen to frame who or what the story is about, so no face is looked for.
    webp = square_picture(photo, faces=part is None, part=part)
    pictures.mkdir(parents=True, exist_ok=True)
    path = pictures / f"{story}.webp"
    path.write_bytes(webp)
    # Before it's listed, so the list never has a picture that isn't there.
    sha256 = hashlib.sha256(webp).hexdigest()
    upload(f"{sha256}.webp", webp)
    images = json.loads(images_path.read_text())["images"]
    images[story] = {"sha256": sha256} | credit | ({"caption": caption} if caption else {})
    ordered = {key: images[key] for key in sorted(images, key=int)}
    images_path.write_text(json.dumps({"images": ordered}, ensure_ascii=False, indent=2) + "\n")
    return path


def _inside(part: tuple[float, float, float, float]) -> bool:
    left, top, width, height = part
    return min(left, top) >= 0 and min(width, height) > 0 and max(left + width, top + height) <= 1
