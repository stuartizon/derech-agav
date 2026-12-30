"""Command-line entry point for the stories step, which ./go runs."""

import argparse
import json
from datetime import UTC, datetime
from pathlib import Path

from .build import write_stories
from .edited import write_edited_dates
from .manifest import map_entry, missing_files, write_manifest


def stories_main() -> None:
    parser = argparse.ArgumentParser(description="Build the stories file the app reads.")
    parser.add_argument("guide", type=Path, help="the street guide in English")
    parser.add_argument("hebrew", type=Path, help="the street guide in Hebrew, for who is a person")
    parser.add_argument("recordings", type=Path, help="the stories' recordings")
    parser.add_argument("images", type=Path, help="the stories' images, with their credits")
    parser.add_argument("streets", type=Path, help="the street index, street-index.json")
    parser.add_argument("sort_names", type=Path, help="the sort names written by hand")
    parser.add_argument("groups", type=Path, help="the groups My Tel Aviv shows the stories in")
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    stories = write_stories(
        args.guide,
        args.hebrew,
        args.recordings,
        args.images,
        args.streets,
        args.sort_names,
        args.groups,
        args.out,
    )
    size = args.out.stat().st_size / 1e6
    print(f"Wrote {args.out}: {len(stories['stories'])} stories, {size:.1f} MB")


def manifest_main() -> None:
    parser = argparse.ArgumentParser(
        description="Write the manifest that points the app to the stories and map on R2."
    )
    parser.add_argument("stories", type=Path, help="the stories file")
    parser.add_argument(
        "on_r2", type=Path, help="the names of the recordings and images on R2, one to a line"
    )
    parser.add_argument("style", type=Path, help="the map style")
    parser.add_argument(
        "current", type=Path, help="the manifest on R2 now, if there is one, for its map"
    )
    parser.add_argument("out", type=Path, help="JSON file to write")
    parser.add_argument("--tiles", help="the SHA-256 of a map just built and published")
    parser.add_argument("--street-shapes", help="the SHA-256 of street shapes just published")
    args = parser.parse_args()
    on_r2 = set(args.on_r2.read_text().split())
    missing = missing_files(args.stories, lambda name: name in on_r2)
    if missing:
        raise SystemExit(
            f"{len(missing)} recordings and images aren't on R2, so the app couldn't download "
            "them: " + ", ".join(missing)
        )
    current = json.loads(args.current.read_text()) if args.current.exists() else None
    map = map_entry(args.style, args.tiles, args.street_shapes, current)
    if map is None:
        print("No map has been published yet, so the manifest has none.")
    manifest = write_manifest(args.stories, args.out, map)
    print(f"Wrote {args.out}:\n{json.dumps(manifest, indent=2)}")


def edited_main() -> None:
    parser = argparse.ArgumentParser(
        description="Write when each published story was last changed, for the review site."
    )
    parser.add_argument("stories", type=Path, help="the stories file about to be published")
    parser.add_argument("recordings", type=Path, help="the stories' recordings")
    parser.add_argument("images", type=Path, help="the stories' images")
    parser.add_argument(
        "before", type=Path, help="the stories file published until now, if there is one"
    )
    parser.add_argument("dates_before", type=Path, help="its dates, if there are any")
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    now = datetime.now(UTC).strftime("%Y-%m-%dT%H:%M:%SZ")
    dates = write_edited_dates(
        args.stories,
        args.recordings,
        args.images,
        args.before,
        args.dates_before,
        now,
        args.out,
    )
    changed = sum(1 for date in dates.values() if date == now)
    print(f"Wrote {args.out}: {len(dates)} stories with a date, {changed} changed now")
