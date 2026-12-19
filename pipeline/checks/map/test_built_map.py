"""Checks on the real map, built from the OpenStreetMap extract, before it is published."""

from pathlib import Path

from derech_agav_pipeline.map.area import TEL_AVIV_YAFO
from derech_agav_pipeline.map.build import check_map
from derech_agav_pipeline.map.tiles import MapFile

SIZE_BUDGET = 20_000_000


def test_passes_the_checks(built_map: Path) -> None:
    assert check_map(built_map) == []


def test_fits_the_size_budget(built_map: Path) -> None:
    assert built_map.stat().st_size < SIZE_BUDGET


def test_covers_the_whole_city(built_map: Path) -> None:
    assert MapFile(built_map).bounds.contains(TEL_AVIV_YAFO)


def test_has_real_streets_with_our_english_names_and_ids(built_map: Path) -> None:
    tiles = MapFile(built_map)

    # Points on Dizengoff Street, Rothschild Boulevard and Yefet Street in Jaffa, which
    # OpenStreetMap calls "Sderot Rothschild".
    for (lon, lat), hebrew, english, street_id in [
        ((34.77428, 32.08449), "דיזנגוף", "Dizengoff", 404),
        ((34.76876, 32.06266), "שדרות רוטשילד", "Rothschild Boulevard", 1103),
        ((34.75603, 32.05467), "יפת", "Yefet", 1994),
    ]:
        roads = tiles.features_at(lon, lat, zoom=15)["roads"]
        found = {road.get("name"): road for road in roads}
        assert hebrew in found, f"{hebrew} not found near {lon}, {lat}: {list(found)}"
        assert found[hebrew].get("name_en") == english, f"{hebrew} is labelled {found[hebrew]}"
        # The app colors in the streets you've walked by ID.
        assert found[hebrew].get("street_id") == street_id, f"{hebrew} has ID {found[hebrew]}"


def test_the_sea_is_west_of_the_beach(built_map: Path) -> None:
    tiles = MapFile(built_map)

    assert tiles.features_at(34.760, 32.080, zoom=15)["sea"] != []
    assert tiles.features_at(34.775, 32.080, zoom=15)["sea"] == []


def test_has_the_city_beaches(built_map: Path) -> None:
    tiles = MapFile(built_map)

    # Frishman Beach.
    assert tiles.features_at(34.7665, 32.078, zoom=15, radius_m=80)["beaches"] != []


def test_sets_the_city_apart_from_its_neighbours(built_map: Path) -> None:
    tiles = MapFile(built_map)

    # Ramat Gan's diamond exchange, across the Ayalon, is outside; Dizengoff Square isn't.
    assert tiles.features_at(34.8075, 32.0835, zoom=15)["outside_city"] != []
    assert tiles.features_at(34.7744, 32.0779, zoom=15)["outside_city"] == []
    # The city limit runs between Tel Aviv and Ramat Gan, across Jabotinsky Street.
    assert tiles.features_at(34.80, 32.08, zoom=12, radius_m=1500)["city_limit"] != []
