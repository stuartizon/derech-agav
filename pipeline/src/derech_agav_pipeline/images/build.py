"""Build the stories' images from the images file: each Commons file cropped square and credited.

Each image is named by a hash of what it's made from: its Commons file, the part of it used,
and the crop's size and version. So the name of every image is known from the file alone, and
only the images not built before are downloaded and cropped. The app checks each image it
downloads against the SHA-256 of its bytes, so that's what the image is stored under on R2, and
each name built before is listed with it. Every image's credit is read from Commons each time,
so it follows any change made there.
"""

import hashlib
import json
from pathlib import Path
from typing import Protocol

from .crop import SIZE, square_picture
from .find import usable

# Bump when the crop changes in a way that changes the images, so every image is cropped again.
CROP_VERSION = 1


class Commons(Protocol):
    def files(self, names: list[str]) -> dict[str, dict]: ...
    def download(self, url: str) -> bytes: ...


class ImageError(Exception):
    """An image in the images file can't be used: its file isn't on Commons, or its licence."""


def image_name(image: dict) -> str:
    """The name of an image on R2, without its extension: a hash of what it's made from."""
    inputs = {
        "file": image["file"].replace(" ", "_"),
        "part": image.get("part"),
        "size": SIZE,
        "crop": CROP_VERSION,
    }
    return hashlib.sha256(json.dumps(inputs).encode()).hexdigest()


def build_images(
    images: dict[str, dict], built_before: dict[str, str], commons: Commons, out: Path
) -> tuple[dict, dict[str, str]]:
    """Each story's image, by the story's Hebrew name: its bytes' `sha256` and its `credit`.

    `built_before` gives the SHA-256 of the bytes of each image built before, by its name. Writes
    each other image into `out` as <sha256>.webp, for uploading to R2 under app/pictures/, and
    also returns their SHA-256s by name. Raises ImageError if a file isn't on Commons or its
    licence can't be met.
    """
    files = commons.files(sorted({image["file"] for image in images.values()}))
    missing = sorted({image["file"] for image in images.values()} - set(files))
    if missing:
        raise ImageError(f"Not on Commons: {', '.join(missing)}")
    unusable = sorted(
        {i["file"] for i in images.values() if not usable(files[i["file"]]["licence"])}
    )
    if unusable:
        raise ImageError(f"Licence can't be met: {', '.join(unusable)}")
    out.mkdir(parents=True, exist_ok=True)
    sha256s = dict(built_before)
    new: dict[str, str] = {}
    built = {}
    for key, image in images.items():
        name, file = image_name(image), files[image["file"]]
        if name not in sha256s:
            part = image.get("part")
            # A part is chosen to frame who or what the story is about, so no face is looked for.
            webp = square_picture(
                commons.download(file["url"]),
                faces=part is None,
                part=tuple(part) if part else None,
            )
            sha256s[name] = new[name] = hashlib.sha256(webp).hexdigest()
            (out / f"{sha256s[name]}.webp").write_bytes(webp)
        built[key] = {
            "sha256": sha256s[name],
            "credit": {
                "author": file["author"],
                "licence": file["licence"],
                "licence_url": file["licence_url"],
                "source": file["page"],
            },
        }
    return built, new
