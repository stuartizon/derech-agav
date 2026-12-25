"""Command-line entry point for adding a story's picture, which ./go runs."""

import argparse
import json
from pathlib import Path

from .add import ImageError, add_image
from .r2 import upload


def add_main() -> None:
    parser = argparse.ArgumentParser(
        description="Crop a photo square as a story's picture, upload it to R2 and list it."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("images", type=Path, help="the JSON file of images to add it to")
    parser.add_argument("pictures", type=Path, help="the folder to save a copy to look at in")
    parser.add_argument("story", help="the story's number")
    parser.add_argument("photo", type=Path, help="the photo to crop")
    parser.add_argument(
        "--source",
        help="a link to where the photo came from, for all but portraits made with Gemini",
    )
    parser.add_argument("--author", required=True, help="who made it")
    parser.add_argument("--licence", required=True, help='its licence, such as "CC BY-SA 4.0"')
    parser.add_argument(
        "--caption", help="a few words on what the picture shows, which the app puts under it"
    )
    parser.add_argument(
        "--part",
        type=float,
        nargs=4,
        metavar=("LEFT", "TOP", "WIDTH", "HEIGHT"),
        help="use only this part of the photo, each a fraction of its width or height, and don't "
        "look for a face",
    )
    args = parser.parse_args()
    credit = {"author": args.author, "licence": args.licence}
    if args.source:
        credit = {"source": args.source} | credit
    try:
        path = add_image(
            args.story,
            args.photo.read_bytes(),
            credit,
            json.loads(args.en.read_text())["entries"],
            args.images,
            args.pictures,
            tuple(args.part) if args.part else None,
            args.caption,
            upload=upload,
        )
    except ImageError as error:
        raise SystemExit(str(error)) from error
    print(f"Uploaded the picture. There's a copy to look at in {path}")
