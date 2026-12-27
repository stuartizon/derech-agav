"""Tests for cropping an image square, around the face when it has one."""

import io

from PIL import Image

from derech_agav_pipeline.images.crop import Box, square_around, square_image


def jpeg(width: int, height: int) -> bytes:
    out = io.BytesIO()
    Image.new("RGB", (width, height), "gray").save(out, "JPEG")
    return out.getvalue()


def test_frames_a_face_with_room_around_it() -> None:
    # A head and shoulders portrait: the face is a third of the width, near the top.
    box = square_around(600, 800, Box(200, 150, 200, 200))

    assert box.width == box.height
    assert box.left <= 200 - 100 and box.left + box.width >= 400 + 100
    # The face found runs from the eyebrows to the chin, so the forehead and hair need room too.
    assert box.top <= 150 - 140 and box.top + box.height >= 350 + 150
    assert box.left >= 0 and box.top >= 0
    assert box.left + box.width <= 600 and box.top + box.height <= 800


def test_keeps_a_square_inside_the_image_when_the_face_is_near_an_edge() -> None:
    box = square_around(600, 800, Box(0, 0, 300, 300))

    assert (box.left, box.top) == (0, 0)
    assert box.width <= 600


def test_without_a_face_takes_the_top_of_a_tall_image_and_the_middle_of_a_wide_one() -> None:
    assert square_around(600, 1000, None) == Box(0, 60, 600, 600)
    assert square_around(1000, 600, None) == Box(200, 0, 600, 600)


def test_makes_a_square_webp() -> None:
    with Image.open(io.BytesIO(square_image(jpeg(300, 400)))) as image:
        assert (image.format, image.size) == ("WEBP", (768, 768))


def test_crops_only_the_part_of_an_image_chosen() -> None:
    halves = Image.new("RGB", (800, 400), "red")
    halves.paste("blue", (400, 0, 800, 400))
    out = io.BytesIO()
    halves.save(out, "PNG")

    right = square_image(out.getvalue(), faces=False, part=(0.5, 0, 0.5, 1))

    with Image.open(io.BytesIO(right)) as image:
        pixel = image.convert("RGB").getpixel((10, 10))
    assert isinstance(pixel, tuple)
    red, _, blue = pixel
    assert blue > 200 and red < 50


def test_puts_a_see_through_image_on_white_not_black() -> None:
    drawing = Image.new("RGBA", (400, 400), (0, 0, 0, 0))
    out = io.BytesIO()
    drawing.save(out, "PNG")

    square = square_image(out.getvalue(), faces=False)

    with Image.open(io.BytesIO(square)) as image:
        pixel = image.convert("RGB").getpixel((10, 10))
    assert pixel == (255, 255, 255)
