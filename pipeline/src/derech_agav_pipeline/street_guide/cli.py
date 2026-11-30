"""Command-line entry point for the street guide step, which ./go runs."""

import argparse
from pathlib import Path

from .fetch import fetch_guide


def street_guide_main() -> None:
    parser = argparse.ArgumentParser(
        description="Fetch the municipal street guide from Wikisource and parse it."
    )
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    entries = fetch_guide(args.out)
    pointers = sum(1 for entry in entries if entry["see"])
    print(f"Wrote {args.out}: {len(entries)} entries, {pointers} of them pointers to others")
