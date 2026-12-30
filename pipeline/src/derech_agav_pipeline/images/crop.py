"""Crop an image square, around the face when it has one, for the app's players."""

import io
from typing import NamedTuple

import cv2
import cv2.data
import numpy as np
from PIL import Image, ImageOps

SIZE = 768

# How big the square is next to the face, and how much of the room above the face it puts above
# it: enough for the whole head and the top of the shoulders, as in a passport photo. The face
# OpenCV finds runs from the eyebrows to the chin, so the forehead and hair need room above it.
_ROOM = 2.8
_ABOVE = 0.4

# Of a tall image with no face, a portrait or a standing figure, the top: the head is there.
_TOP = 0.15


class Box(NamedTuple):
    left: int
    top: int
    width: int
    height: int


def square_around(width: int, height: int, face: Box | None) -> Box:
    """The square to crop from an image this big, framing the face if it has one."""
    if face is None:
        side = min(width, height)
        return Box((width - side) // 2, int((height - side) * _TOP), side, side)
    side = min(width, height, round(max(face.width, face.height) * _ROOM))
    left = face.left + face.width // 2 - side // 2
    top = face.top - round((side - face.height) * _ABOVE)
    return Box(_within(left, side, width), _within(top, side, height), side, side)


def _within(start: int, side: int, length: int) -> int:
    return max(0, min(start, length - side))


def find_face(image: Image.Image) -> Box | None:
    """The biggest face in the image, or None if it finds none."""
    grey = np.asarray(image.convert("L"))
    detector = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_frontalface_default.xml")
    # Smaller "faces" are usually a pattern in the background, or someone else in the image.
    smallest = max(24, min(grey.shape) // 8)
    faces = detector.detectMultiScale(
        grey, scaleFactor=1.1, minNeighbors=6, minSize=(smallest, smallest)
    )
    if len(faces) == 0:
        return None
    left, top, width, height = max(faces, key=lambda f: f[2] * f[3])
    return Box(int(left), int(top), int(width), int(height))


def _on_white(image: Image.Image) -> Image.Image:
    """The image in RGB, with any see-through part white, as on its Commons page, not black."""
    rgba = image.convert("RGBA")
    white = Image.new("RGBA", rgba.size, "white")
    return Image.alpha_composite(white, rgba).convert("RGB")


def square_image(
    data: bytes, faces: bool = True, part: tuple[float, float, float, float] | None = None
) -> Image.Image:
    """The image cropped square, around its face if `faces` and it has one.

    With `part`, only that part of the image is used: its left, top, width and height, each as
    a fraction of the image's, such as (0, 0, 0.5, 1) for its left half.
    """
    with Image.open(io.BytesIO(data)) as opened:
        image = _on_white(ImageOps.exif_transpose(opened))
    if part:
        left, top, width, height = part
        image = image.crop(
            (
                round(left * image.width),
                round(top * image.height),
                round((left + width) * image.width),
                round((top + height) * image.height),
            )
        )
    face = find_face(image) if faces else None
    box = square_around(image.width, image.height, face)
    square = image.crop((box.left, box.top, box.left + box.width, box.top + box.height))
    return square.resize((SIZE, SIZE), Image.Resampling.LANCZOS)


def to_webp(image: Image.Image, quality: int) -> bytes:
    """The image as a WebP, at a quality from 0, the smallest file, to 100."""
    out = io.BytesIO()
    image.save(out, "WEBP", quality=quality, method=6)
    return out.getvalue()
