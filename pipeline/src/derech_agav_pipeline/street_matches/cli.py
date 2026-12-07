"""Command-line entry point for the street matches step, which ./go runs."""

import argparse
import json
from collections import Counter
from pathlib import Path

from .match import write_matches


def street_matches_main() -> None:
    parser = argparse.ArgumentParser(
        description="Match the street guide's entries to the street shapes, by Hebrew name."
    )
    parser.add_argument("shapes", type=Path, help="the street shapes, streets.geojson")
    parser.add_argument("guide", type=Path, help="the parsed Hebrew guide")
    parser.add_argument("out", type=Path, help="the streets file to update, streets.json")
    args = parser.parse_args()
    rows = write_matches(args.shapes, args.guide, args.out)

    unchecked = [row["street"] for row in rows if row["match"] == "none"]
    if unchecked:
        print(f"Streets to check by hand ({len(unchecked)}):")
        print("\n".join(f"  {street}" for street in unchecked))
    matched = {row["entry"] for row in rows if row["entry"]}
    entries = json.loads(args.guide.read_text())["entries"]
    unused = [e["name"] for e in entries if e["text"] and e["name"] not in matched]
    print(f"Guide entries with no street ({len(unused)}):")
    print("\n".join(f"  {name}" for name in unused))
    counts = Counter(row["match"] for row in rows)
    summary = ", ".join(f"{count} {how}" for how, count in counts.most_common())
    print(f"Wrote {args.out}: {len(rows)} streets, {summary}")
