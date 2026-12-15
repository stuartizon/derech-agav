"""Command-line entry points for finding the stories' pictures, which ./go runs."""

import argparse
import json
import os
from pathlib import Path

from .find import find_pictures
from .pick import ClaudePicker
from .review import review_page
from .wikimedia import Wikimedia


def find_main() -> None:
    parser = argparse.ArgumentParser(
        description="Find a picture on Wikidata and Wikimedia Commons for each story, or the "
        "named ones, skipping those already looked up unless they've changed."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("pictures", type=Path, help="JSON file of pictures to update")
    parser.add_argument("out", type=Path, help="folder to write the new pictures to, for uploading")
    parser.add_argument(
        "names", nargs="*", help="the stories, by English or Hebrew name (all if none)"
    )
    parser.add_argument("--again", action="store_true", help="look the named stories up again")
    parser.add_argument(
        "--choices",
        type=Path,
        help="JSON file of Commons files chosen by hand for stories, by Hebrew name",
    )
    args = parser.parse_args()
    choices = {}
    if args.choices and args.choices.exists():
        chosen = json.loads(args.choices.read_text())["choices"]
        choices = {key: choice["file"] for key, choice in chosen.items()}
    pictures = find_pictures(
        args.en,
        args.pictures,
        args.out,
        Wikimedia(),
        ClaudePicker(),
        os.environ["R2_PUBLIC_URL"],
        args.names or None,
        args.again,
        choices,
    )
    with_picture = sum(1 for found in pictures.values() if found["picture"])
    print(f"Found pictures for {with_picture} of {len(pictures)} stories")


def review_main() -> None:
    parser = argparse.ArgumentParser(description="Build a web page for checking the pictures.")
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("pictures", type=Path, help="the JSON file of pictures")
    parser.add_argument("out", type=Path, help="the page to write")
    args = parser.parse_args()
    page = review_page(
        json.loads(args.en.read_text())["entries"],
        json.loads(args.pictures.read_text())["pictures"],
    )
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(page)
    print(f"Wrote {args.out}")
