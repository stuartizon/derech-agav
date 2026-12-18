"""Build the stories' images from the images file: each Commons file cropped square and credited.

Each image is named by a hash of what it's made from (its key): its Commons file, the part of it
used, and the crop's size and version. So the name of every image is known from the file alone,
and only the images not on R2 yet are downloaded and cropped. The app checks each image it
downloads against the MD5 of its bytes that R2 sends as its ETag. Every image's credit is read
from Commons each time, so it follows any change made there.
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
    images: dict[str, dict], built_before: set[str], commons: Commons, out: Path
) -> tuple[dict, list[str]]:
    """Each story's image, by the story's Hebrew name: its `key` and its `credit`.

    `built_before` names the images already on R2. Writes each other image into `out` as
    <key>.webp, for uploading to R2 under app/images/, and also returns their names. Raises
    ImageError if a file isn't on Commons or its licence can't be met.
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
    new: list[str] = []
    built = {}
    for key, image in images.items():
        name, file = image_name(image), files[image["file"]]
        if name not in built_before and name not in new:
            part = image.get("part")
            # A part is chosen to frame who or what the story is about, so no face is looked for.
            webp = square_picture(
                commons.download(file["url"]),
                faces=part is None,
                part=tuple(part) if part else None,
            )
            (out / f"{name}.webp").write_bytes(webp)
            new.append(name)
        built[key] = {
            "key": name,
            "credit": {
                "author": file["author"],
                "licence": file["licence"],
                "licence_url": file["licence_url"],
                "source": file["page"],
            },
        }
    return built, new
