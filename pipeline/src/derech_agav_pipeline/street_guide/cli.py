"""Command-line entry point for the street guide step, which ./go runs."""

import argparse
from pathlib import Path

from .fetch import download_since_2005, fetch_guide
from .opening import ClaudeOpener, open_stories
from .point_names import ClaudePointer, point_names
from .respell import ClaudeRespeller, follow_street_titles, respell_guide
from .since_2005 import pdf_text
from .translate import ClaudeTranslator, translate_guide


def street_guide_main() -> None:
    parser = argparse.ArgumentParser(
        description="Fetch the municipal street guide from Wikisource and the PDF of the "
        "streets named since 2005, and parse them."
    )
    parser.add_argument("out", type=Path, help="JSON file to write")
    parser.add_argument(
        "--since-2005",
        type=Path,
        help="a copy of the PDF of the streets named since 2005, to use instead of downloading it",
    )
    args = parser.parse_args()
    since_2005 = args.since_2005
    entries = fetch_guide(
        args.out,
        get_since_2005=(lambda: pdf_text(since_2005)) if since_2005 else download_since_2005,
    )
    pointers = sum(1 for entry in entries if entry["see"])
    new = sum(1 for entry in entries if entry["revision"] is None)
    print(
        f"Wrote {args.out}: {len(entries)} entries, {pointers} of them pointers to others, "
        f"{new} of them from the streets named since 2005"
    )


def translate_main() -> None:
    parser = argparse.ArgumentParser(
        description="Translate the street guide's entries into English with Claude, "
        "respell their names to follow the streets' English names, and write the "
        "sentence each story opens with, and draft pointed Hebrew for the names the stories "
        "will be recorded with."
    )
    parser.add_argument("guide", type=Path, help="the parsed Hebrew guide")
    parser.add_argument("index", type=Path, help="the street index, with English street names")
    parser.add_argument("register", type=Path, help="the street register, from data.gov.il")
    parser.add_argument("out", type=Path, help="JSON file of translations to update")
    parser.add_argument("names", nargs="*", help="only these entries, by Hebrew name")
    args = parser.parse_args()
    names = args.names or None
    entries = translate_guide(args.guide, args.out, ClaudeTranslator(), names)
    print(f"Wrote {args.out}: {len(entries)} entries in English")
    changes = respell_guide(
        args.guide, args.index, args.register, args.out, ClaudeRespeller(), names, workers=8
    )
    print(f"Respelled {len(changes)} names to follow the streets")
    for he_name, change in follow_street_titles(args.index, args.out):
        print(f"{he_name}: title {change['from']} → {change['to']}")
    openings = open_stories(args.index, args.out, ClaudeOpener(), names, workers=8)
    print(f"Wrote {len(openings)} openings")
    pointed = args.out.parent / "pointed-names.json"
    added = point_names(args.guide, args.out, pointed, ClaudePointer(), names, workers=8)
    unsure = sum(1 for _, _, sure in added if not sure)
    print(f"Added {len(added)} pointed names, {unsure} of them for checking")
