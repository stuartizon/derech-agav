"""The edge of Tel Aviv-Yafo, so the map can set the city apart from its neighbours.

The map covers a rectangle around the city, so it also shows bits of Ramat Gan,
Givatayim, Bat Yam and Holon. The style fades the land outside the city and draws
a line along the city limit. Both are built here from the municipal boundary,
which runs out to sea, so the sea is left out of each.
"""

from shapely.geometry import Polygon
from shapely.geometry.base import BaseGeometry

# How far out to sea, in degrees (about 20 m), the city limit is cut back from. The
# boundary sometimes runs along the shore, and this keeps it from leaving scraps there.
_SHORE = 0.0002


def outside_city(area: Polygon, city: BaseGeometry, sea: BaseGeometry) -> BaseGeometry:
    """The land in `area` that's outside the city."""
    return area.difference(city).difference(sea)


def city_limit(city: BaseGeometry, sea: BaseGeometry) -> BaseGeometry:
    """The city's boundary, where it runs over land."""
    return city.boundary.difference(sea.buffer(_SHORE))
