"""Build the street shapes the app matches your location against."""

from dataclasses import dataclass
from pathlib import Path

from shapely.geometry import MultiLineString
from shapely.geometry.base import BaseGeometry

# Tel Aviv-Yafo's Wikidata ID, which picks out its municipal boundary in OpenStreetMap.
TEL_AVIV_YAFO_WIKIDATA = "Q33935"


@dataclass(frozen=True)
class Street:
    """A named street: every OpenStreetMap way in the city with that Hebrew name."""

    name: str
    name_en: str | None
    osm_way_ids: list[int]
    geometry: MultiLineString


def read_city(osm_path: Path) -> BaseGeometry:
    raise NotImplementedError


def read_streets(osm_path: Path, city: BaseGeometry) -> list[Street]:
    raise NotImplementedError


def build_streets(osm_path: Path, out_path: Path) -> list[Street]:
    raise NotImplementedError
