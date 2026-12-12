"""Command-line entry point for recording the stories, which ./go runs."""

import argparse
import json
import os
from pathlib import Path

from ..street_guide.spoken import load_pointed_names
from .check import GeminiListener, both, pace
from .record import GeminiBatch, record_stories
from .review import review_page


def record_main() -> None:
    parser = argparse.ArgumentParser(
        description="Record the named stories with Gemini's text to speech, skipping any already "
        "recorded from the same text, voice and style."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("pointed", type=Path, help="the list of pointed Hebrew names")
    parser.add_argument("recordings", type=Path, help="JSON file of recordings to update")
    parser.add_argument("out", type=Path, help="folder to write the new MP3s to, for uploading")
    parser.add_argument("names", nargs="+", help="the stories, by English or Hebrew name")
    parser.add_argument("--again", action="store_true", help="record them again, for a new take")
    parser.add_argument(
        "--batch-size",
        type=int,
        default=25,
        help="how many stories to ask Gemini for in each batch (default 25)",
    )
    parser.add_argument(
        "--retakes",
        type=int,
        default=2,
        help="how many more times to take a story whose take has problems (default 2)",
    )
    args = parser.parse_args()
    public_url = os.environ["R2_PUBLIC_URL"]
    recorded = record_stories(
        args.en,
        args.pointed,
        args.recordings,
        args.out,
        GeminiBatch(),
        args.names,
        public_url,
        args.again,
        batch_size=args.batch_size,
        check=both(pace, GeminiListener()),
        retakes=args.retakes,
    )
    print(f"Recorded {len(recorded)} of {len(args.names)} stories")


def review_main() -> None:
    parser = argparse.ArgumentParser(
        description="Build a web page for listening to the recorded stories, newest take first, "
        "marking those new or re-taken since an earlier list of recordings."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("pointed", type=Path, help="the list of pointed Hebrew names")
    parser.add_argument("recordings", type=Path, help="the JSON file of recordings")
    parser.add_argument(
        "before", type=Path, help="an earlier JSON file of recordings, usually main's"
    )
    parser.add_argument("out", type=Path, help="the page to write")
    args = parser.parse_args()
    before = json.loads(args.before.read_text())["recordings"] if args.before.exists() else {}
    page = review_page(
        json.loads(args.en.read_text())["entries"],
        load_pointed_names(args.pointed),
        json.loads(args.recordings.read_text())["recordings"],
        before,
    )
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(page)
    print(f"Wrote {args.out}")
