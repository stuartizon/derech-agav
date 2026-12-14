"""Command-line entry point for the stories step, which ./go runs."""

import argparse
from pathlib import Path

from .build import write_stories


def stories_main() -> None:
    parser = argparse.ArgumentParser(description="Build the stories file the app reads.")
    parser.add_argument("guide", type=Path, help="the street guide in English")
    parser.add_argument("recordings", type=Path, help="the stories' recordings")
    parser.add_argument("streets", type=Path, help="the street index, street-index.json")
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    stories = write_stories(args.guide, args.recordings, args.streets, args.out)
    size = args.out.stat().st_size / 1e6
    print(f"Wrote {args.out}: {len(stories['stories'])} stories, {size:.1f} MB")
