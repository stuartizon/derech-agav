"""Command-line entry points for finding and building the stories' images, which ./go runs."""

import argparse
import json
from pathlib import Path

from .build import build_images
from .find import find_images
from .pick import ClaudePicker
from .review import review_page
from .wikimedia import Wikimedia


def find_main() -> None:
    parser = argparse.ArgumentParser(
        description="Add an image from Wikidata and Wikimedia Commons for each story, or each "
        "named story, that isn't in the images file yet."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("images", type=Path, help="JSON file of images to add to")
    parser.add_argument(
        "names", nargs="*", help="the stories, by English or Hebrew name (all if none)"
    )
    args = parser.parse_args()
    added = find_images(args.en, args.images, Wikimedia(), ClaudePicker(), args.names or None)
    print(f"Found images for {len(added)} stories")


def build_main() -> None:
    parser = argparse.ArgumentParser(
        description="Crop each story's image from Commons, unless it's on R2 already, and list "
        "every image's name and credit."
    )
    parser.add_argument("images", type=Path, help="the JSON file of images")
    parser.add_argument("on_r2", type=Path, help="text file of the image names already on R2")
    parser.add_argument("out", type=Path, help="folder to write the new images to, for uploading")
    parser.add_argument("built", type=Path, help="JSON file to write each image's name and credit")
    args = parser.parse_args()
    on_r2 = set()
    if args.on_r2.exists():
        on_r2 = {line.removesuffix(".webp") for line in args.on_r2.read_text().split()}
    built = build_images(
        json.loads(args.images.read_text())["images"], on_r2, Wikimedia(), args.out
    )
    args.built.parent.mkdir(parents=True, exist_ok=True)
    args.built.write_text(json.dumps({"images": built}, ensure_ascii=False, indent=2) + "\n")
    print(f"Built {len(list(args.out.glob('*.webp')))} new images of {len(built)}")


def review_main() -> None:
    parser = argparse.ArgumentParser(description="Build a web page for checking the images.")
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("built", type=Path, help="the JSON file build-images wrote")
    parser.add_argument("out", type=Path, help="the page to write")
    args = parser.parse_args()
    page = review_page(
        json.loads(args.en.read_text())["entries"],
        json.loads(args.built.read_text())["images"],
    )
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(page)
    print(f"Wrote {args.out}")
