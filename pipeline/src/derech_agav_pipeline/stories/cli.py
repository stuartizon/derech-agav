"""Command-line entry point for the stories step, which ./go runs."""

import argparse
from pathlib import Path

from .build import write_stories
from .manifest import missing_recordings, write_manifest


def stories_main() -> None:
    parser = argparse.ArgumentParser(description="Build the stories file the app reads.")
    parser.add_argument("guide", type=Path, help="the street guide in English")
    parser.add_argument("recordings", type=Path, help="the stories' recordings")
    parser.add_argument("pictures", type=Path, help="the stories' pictures")
    parser.add_argument("streets", type=Path, help="the street index, street-index.json")
    parser.add_argument("public_url", help="the R2 bucket's public URL, with no trailing slash")
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    stories = write_stories(
        args.guide, args.recordings, args.pictures, args.streets, args.public_url, args.out
    )
    size = args.out.stat().st_size / 1e6
    print(f"Wrote {args.out}: {len(stories['stories'])} stories, {size:.1f} MB")


def manifest_main() -> None:
    parser = argparse.ArgumentParser(
        description="Write the manifest that points the app to a stories file on R2."
    )
    parser.add_argument("stories", type=Path, help="the stories file")
    parser.add_argument("public_url", help="the R2 bucket's public URL, with no trailing slash")
    parser.add_argument(
        "on_r2", type=Path, help="the names of the recording files on R2, one to a line"
    )
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    on_r2 = set(args.on_r2.read_text().split())
    missing = missing_recordings(args.stories, lambda url: url.rsplit("/", 1)[-1] in on_r2)
    if missing:
        raise SystemExit(
            f"{len(missing)} recordings aren't on R2, so the app couldn't download them: "
            + ", ".join(missing)
        )
    manifest = write_manifest(args.stories, args.public_url, args.out)
    print(f"Wrote {args.out}, pointing to {manifest['stories']['url']}")
