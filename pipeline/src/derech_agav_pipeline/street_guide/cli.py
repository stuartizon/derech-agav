"""Command-line entry point for the street guide step, which ./go runs."""

import argparse
from pathlib import Path

from .fetch import fetch_guide
from .translate import ClaudeTranslator, translate_guide


def street_guide_main() -> None:
    parser = argparse.ArgumentParser(
        description="Fetch the municipal street guide from Wikisource and parse it."
    )
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    entries = fetch_guide(args.out)
    pointers = sum(1 for entry in entries if entry["see"])
    print(f"Wrote {args.out}: {len(entries)} entries, {pointers} of them pointers to others")


def translate_main() -> None:
    parser = argparse.ArgumentParser(
        description="Translate the street guide's entries into English with Claude."
    )
    parser.add_argument("guide", type=Path, help="the parsed Hebrew guide")
    parser.add_argument("out", type=Path, help="JSON file of translations to update")
    parser.add_argument("names", nargs="*", help="translate only these entries, by Hebrew name")
    args = parser.parse_args()
    entries = translate_guide(args.guide, args.out, ClaudeTranslator(), args.names or None)
    print(f"Wrote {args.out}: {len(entries)} entries in English")
