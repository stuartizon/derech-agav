"""The area the map covers, and its zoom range."""

from dataclasses import dataclass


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

# The city plus about 1 km on every side, so the map doesn't stop dead at its edge.
MAP_BOUNDS = Bounds(west=34.73, south=32.02, east=34.87, north=32.16)

# Zoom 10 shows the whole city on a phone; 15 shows every footpath and building.
# The app overzooms beyond 15.
MIN_ZOOM = 10
MAX_ZOOM = 15
