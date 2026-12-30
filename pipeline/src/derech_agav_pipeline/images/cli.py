"""Command-line entry point for adding a story's image, which ./go runs."""

import argparse
import json
from pathlib import Path

from .add import ImageError, add_image
from .r2 import upload


def add_main() -> None:
    parser = argparse.ArgumentParser(
        description="Crop an image square as a story's image, upload it to R2 and list it."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("images", type=Path, help="the JSON file of images to add it to")
    parser.add_argument("copies", type=Path, help="the folder to save a copy to look at in")
    parser.add_argument("story", help="the story's number")
    parser.add_argument("image", type=Path, help="the image to crop")
    parser.add_argument(
        "--caption",
        help="if the scene needs explaining, a few words on it, which the app puts under it",
    )
    parser.add_argument(
        "--part",
        type=float,
        nargs=4,
        metavar=("LEFT", "TOP", "WIDTH", "HEIGHT"),
        help="use only this part of the image, each a fraction of its width or height, and don't "
        "look for a face",
    )
    args = parser.parse_args()
    try:
        path = add_image(
            args.story,
            args.image.read_bytes(),
            json.loads(args.en.read_text())["entries"],
            args.images,
            args.copies,
            tuple(args.part) if args.part else None,
            args.caption,
            upload=upload,
        )
    except ImageError as error:
        raise SystemExit(str(error)) from error
    print(f"Uploaded the image. There's a copy to look at in {path}")
