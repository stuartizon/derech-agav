"""Command-line entry point for fetching the street register, which ./go runs."""

import argparse
from pathlib import Path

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
