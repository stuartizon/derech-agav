"""Command-line entry points for the street ID steps, which ./go runs."""

import argparse
from collections import Counter
from pathlib import Path

from .assign import write_ids
from .fetch import fetch_register


def fetch_register_main() -> None:
    parser = argparse.ArgumentParser(
        description="Fetch Tel Aviv-Yafo's rows of the national street register."
    )
    parser.add_argument("out", type=Path, help="JSON file to write")
    args = parser.parse_args()
    rows = fetch_register(args.out)
    official = sum(row["code"] == row["official_code"] for row in rows)
    print(f"Wrote {args.out}: {official} streets, {len(rows) - official} other names")


def assign_ids_main() -> None:
    parser = argparse.ArgumentParser(description="Give each street a permanent ID.")
    parser.add_argument("shapes", type=Path, help="the street shapes, streets.geojson")
    parser.add_argument("register", type=Path, help="the street register, from data.gov.il")
    parser.add_argument("out", type=Path, help="the streets file to update, streets.json")
    args = parser.parse_args()
    before = args.out.read_text() if args.out.exists() else ""
    rows = write_ids(args.shapes, args.register, args.out)

    new = [row for row in rows if f'"street": "{row["street"]}"' not in before]
    to_check = [row for row in new if row["match"] != "same name"]
    if to_check:
        print(f"New rows to check by hand before publishing ({len(to_check)}):")
        for row in to_check:
            print(f"  {row['street']}: {row['id']} {row['register'] or ''} ({row['match']})")
    counts = Counter(row["match"] for row in rows)
    summary = ", ".join(f"{count} {how}" for how, count in counts.most_common())
    print(f"Wrote {args.out}: {len(rows)} streets, {len(new)} new; {summary}")
