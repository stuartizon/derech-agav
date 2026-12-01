"""Match the street guide's entries to the street shapes, by Hebrew name."""

from pathlib import Path


def match_streets(streets: list[str], entries: list[dict], checked: list[dict]) -> list[dict]:
    raise NotImplementedError


def write_matches(shapes_path: Path, guide_path: Path, out_path: Path) -> list[dict]:
    raise NotImplementedError
