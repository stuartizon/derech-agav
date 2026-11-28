"""Build the offline Tel Aviv map."""

from pathlib import Path


def build_map(osm_path: Path, out_path: Path) -> None:
    raise NotImplementedError


def check_map(path: Path) -> list[str]:
    raise NotImplementedError
