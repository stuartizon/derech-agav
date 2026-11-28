"""The area the map covers, and its zoom range."""

from dataclasses import dataclass
from pathlib import Path

import yaml


@dataclass(frozen=True)
class Bounds:
    """A longitude and latitude box, in degrees."""

    west: float
    south: float
    east: float
    north: float

    def contains(self, other: "Bounds") -> bool:
        return (
            self.west <= other.west
            and self.south <= other.south
            and self.east >= other.east
            and self.north >= other.north
        )

    def as_arg(self) -> str:
        return f"{self.west},{self.south},{self.east},{self.north}"


# The bounding box of the Tel Aviv-Yafo municipal boundary in OpenStreetMap.
TEL_AVIV_YAFO = Bounds(west=34.7425, south=32.0293, east=34.8516, north=32.1469)

# The map's bounds and zooms are set in the Planetiler schema, which builds it.
_SCHEMA_ARGS = yaml.safe_load(Path(__file__).with_name("planetiler.yml").read_text())["args"]
MAP_BOUNDS = Bounds(*(float(n) for n in str(_SCHEMA_ARGS["bounds"]).split(",")))
MIN_ZOOM: int = _SCHEMA_ARGS["minzoom"]
MAX_ZOOM: int = _SCHEMA_ARGS["maxzoom"]
