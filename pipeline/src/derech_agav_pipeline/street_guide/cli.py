"""Command-line entry point for the street guide step, which ./go runs."""

import argparse
from pathlib import Path

from .fetch import fetch_guide
from .opening import ClaudeOpener, open_stories
from .respell import ClaudeRespeller, follow_street_titles, respell_guide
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
        description="Translate the street guide's entries into English with Claude, "
        "respell their names to follow the streets' English names, and write the "
        "sentence each story opens with."
    )
    parser.add_argument("guide", type=Path, help="the parsed Hebrew guide")
    parser.add_argument("index", type=Path, help="the street index, with English street names")
    parser.add_argument("out", type=Path, help="JSON file of translations to update")
    parser.add_argument("names", nargs="*", help="only these entries, by Hebrew name")
    args = parser.parse_args()
    names = args.names or None
    entries = translate_guide(args.guide, args.out, ClaudeTranslator(), names)
    print(f"Wrote {args.out}: {len(entries)} entries in English")
    changes = respell_guide(args.guide, args.index, args.out, ClaudeRespeller(), names, workers=8)
    print(f"Respelled {len(changes)} names to follow the streets")
    for he_name, change in follow_street_titles(args.index, args.out):
        print(f"{he_name}: title {change['from']} → {change['to']}")
    openings = open_stories(args.index, args.out, ClaudeOpener(), names, workers=8)
    print(f"Wrote {len(openings)} openings")
