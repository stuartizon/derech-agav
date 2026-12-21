"""Crop a picture square, around the face when it has one, for the app's players."""

import io
from typing import NamedTuple

import cv2
import cv2.data
import numpy as np
from PIL import Image, ImageOps

SIZE = 768

# How big the square is next to the face: enough for the whole head and the top of the shoulders,
# as in a passport photo. The face OpenCV finds runs from the eyebrows to the chin, so the
# forehead and hair need room above it, as a share of the face's height, whatever room is left
# below. In a close-up, where the square can be no wider than the picture, the room above comes
# out of the shoulders, but never out of the chin.
_ROOM = 2.8
_HAIR = 0.75
_CHIN = 0.15

# Of a tall picture with no face, a portrait or a standing figure, the top: the head is there.
_TOP = 0.15


class Box(NamedTuple):
    left: int
    top: int
    width: int
    height: int


def square_around(width: int, height: int, face: Box | None) -> Box:
    """The square to crop from a picture this big, framing the face if it has one."""
    if face is None:
        side = min(width, height)
        return Box((width - side) // 2, int((height - side) * _TOP), side, side)
    side = min(width, height, round(max(face.width, face.height) * _ROOM))
    left = face.left + face.width // 2 - side // 2
    top = face.top - round(min(face.height * _HAIR, side - face.height * (1 + _CHIN)))
    return Box(_within(left, side, width), _within(top, side, height), side, side)


def _within(start: int, side: int, length: int) -> int:
    return max(0, min(start, length - side))


def find_face(picture: Image.Image) -> Box | None:
    """The biggest face in the picture, or None if it finds none."""
    grey = np.asarray(picture.convert("L"))
    detector = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_frontalface_default.xml")
    # Smaller "faces" are usually a pattern in the background, or someone else in the picture.
    smallest = max(24, min(grey.shape) // 8)
    faces = detector.detectMultiScale(
        grey, scaleFactor=1.1, minNeighbors=6, minSize=(smallest, smallest)
    )
    if len(faces) == 0:
        return None
    left, top, width, height = max(faces, key=lambda f: f[2] * f[3])
    return Box(int(left), int(top), int(width), int(height))


def _on_white(picture: Image.Image) -> Image.Image:
    """The picture in RGB, with any see-through part white, as on its Commons page, not black."""
    rgba = picture.convert("RGBA")
    white = Image.new("RGBA", rgba.size, "white")
    return Image.alpha_composite(white, rgba).convert("RGB")


def square_picture(
    data: bytes, faces: bool = True, part: tuple[float, float, float, float] | None = None
) -> bytes:
    """The picture cropped square, around its face if `faces` and it has one, as a WebP.

    With `part`, only that part of the picture is used: its left, top, width and height, each as
    a fraction of the picture's, such as (0, 0, 0.5, 1) for its left half.
    """
    with Image.open(io.BytesIO(data)) as opened:
        picture = _on_white(ImageOps.exif_transpose(opened))
    if part:
        left, top, width, height = part
        picture = picture.crop(
            (
                round(left * picture.width),
                round(top * picture.height),
                round((left + width) * picture.width),
                round((top + height) * picture.height),
            )
        )
    face = find_face(picture) if faces else None
    box = square_around(picture.width, picture.height, face)
    square = picture.crop((box.left, box.top, box.left + box.width, box.top + box.height))
    out = io.BytesIO()
    square.resize((SIZE, SIZE), Image.Resampling.LANCZOS).save(out, "WEBP", quality=82, method=6)
    return out.getvalue()
