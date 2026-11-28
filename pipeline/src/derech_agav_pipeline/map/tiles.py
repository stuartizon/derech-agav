"""Read a PMTiles map file, to check what's in it."""

from pathlib import Path
from typing import Any

from .area import Bounds


class MapFile:
    def __init__(self, path: Path) -> None:
        self.path = path

    @property
    def bounds(self) -> Bounds:
        raise NotImplementedError

    @property
    def min_zoom(self) -> int:
        raise NotImplementedError

    @property
    def max_zoom(self) -> int:
        raise NotImplementedError

    @property
    def layers(self) -> set[str]:
        raise NotImplementedError

    def features_at(
        self, lon: float, lat: float, zoom: int, radius_m: float = 30
    ) -> dict[str, list[dict[str, Any]]]:
        raise NotImplementedError
