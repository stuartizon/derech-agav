"""Command-line entry points for the images steps, which ./go runs."""

import argparse
import json
from pathlib import Path

from .add import ImageError, add_image
from .review import review_page


def add_main() -> None:
    parser = argparse.ArgumentParser(
        description="Crop a photo square as a story's picture, and list its credit."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("images", type=Path, help="the JSON file of images to add it to")
    parser.add_argument("pictures", type=Path, help="the folder of new pictures to upload to R2")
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
        )
    except ImageError as error:
        raise SystemExit(str(error)) from error
    print(f"Wrote {path}")


def review_main() -> None:
    parser = argparse.ArgumentParser(
        description="Build a web page of the pictures that are new or changed since an earlier "
        "list of images."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("images", type=Path, help="the JSON file of images")
    parser.add_argument("before", type=Path, help="an earlier JSON file of images, usually main's")
    parser.add_argument("out", type=Path, help="the page to write")
    args = parser.parse_args()
    page = review_page(
        json.loads(args.en.read_text())["entries"],
        json.loads(args.images.read_text())["images"],
        json.loads(args.before.read_text())["images"],
    )
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(page)
    print(f"Wrote {args.out}")
