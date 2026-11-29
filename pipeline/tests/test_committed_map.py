"""Checks on the map that ships in the app, built from the real OpenStreetMap extract."""

from pathlib import Path

from derech_agav_pipeline.map.area import TEL_AVIV_YAFO
from derech_agav_pipeline.map.build import check_map
from derech_agav_pipeline.map.tiles import MapFile

COMMITTED_MAP = Path(__file__).parents[2] / "app/src/main/assets/map/tel-aviv.pmtiles"
SIZE_BUDGET = 20_000_000


def test_passes_the_checks() -> None:
    assert check_map(COMMITTED_MAP) == []


def test_fits_the_size_budget() -> None:
    assert COMMITTED_MAP.stat().st_size < SIZE_BUDGET


def test_covers_the_whole_city() -> None:
    assert MapFile(COMMITTED_MAP).bounds.contains(TEL_AVIV_YAFO)


def test_has_real_streets_with_english_names() -> None:
    tiles = MapFile(COMMITTED_MAP)

    # Points on Dizengoff Street, Rothschild Boulevard and Yefet Street in Jaffa.
    for (lon, lat), hebrew in [
        ((34.77428, 32.08449), "דיזנגוף"),
        ((34.76876, 32.06266), "שדרות רוטשילד"),
        ((34.75603, 32.05467), "יפת"),
    ]:
        names = {road.get("name") for road in tiles.features_at(lon, lat, zoom=15)["roads"]}
        assert hebrew in names, f"{hebrew} not found near {lon}, {lat}: {names}"
        english = [
            r.get("name_en")
            for r in tiles.features_at(lon, lat, zoom=15)["roads"]
            if r.get("name") == hebrew
        ]
        assert any(english), f"{hebrew} has no English name"


def test_the_sea_is_west_of_the_beach() -> None:
    tiles = MapFile(COMMITTED_MAP)

    assert tiles.features_at(34.760, 32.080, zoom=15)["sea"] != []
    assert tiles.features_at(34.775, 32.080, zoom=15)["sea"] == []


def test_has_the_city_beaches() -> None:
    tiles = MapFile(COMMITTED_MAP)

    # Frishman Beach.
    assert tiles.features_at(34.7665, 32.078, zoom=15, radius_m=80)["beaches"] != []
