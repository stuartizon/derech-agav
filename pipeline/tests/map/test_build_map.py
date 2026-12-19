from pathlib import Path

from derech_agav_pipeline.map.area import MAP_BOUNDS, MAX_ZOOM, MIN_ZOOM
from derech_agav_pipeline.map.build import check_map
from derech_agav_pipeline.map.tiles import MapFile

from ..osm_fixture import (
    BEACH,
    BUILDING,
    CITY,
    DIZENGOFF,
    FOOTPATH,
    INLAND,
    PARK,
    POND,
    SEA,
)

LAYERS = {"sea", "water", "beaches", "parks", "roads", "buildings", "outside_city", "city_limit"}


def test_covers_the_map_area_at_the_planned_zooms(fixture_map: Path) -> None:
    tiles = MapFile(fixture_map)

    assert tiles.bounds == MAP_BOUNDS
    assert (tiles.min_zoom, tiles.max_zoom) == (MIN_ZOOM, MAX_ZOOM)


def test_has_only_the_layers_the_map_draws(fixture_map: Path) -> None:
    assert MapFile(fixture_map).layers == LAYERS


def test_streets_have_hebrew_names_and_our_english_names(fixture_map: Path) -> None:
    roads = MapFile(fixture_map).features_at(*DIZENGOFF, zoom=15)["roads"]

    # OpenStreetMap calls it "Dizengoff Street", but the street index calls it "Dizengoff".
    dizengoff = next(road for road in roads if road.get("name") == "דיזנגוף")
    assert dizengoff["name_en"] == "Dizengoff"
    assert dizengoff["class"] == "residential"


def test_streets_in_the_city_have_their_ids(fixture_map: Path) -> None:
    roads = MapFile(fixture_map).features_at(*DIZENGOFF, zoom=15)["roads"]

    dizengoff = next(road for road in roads if road.get("name") == "דיזנגוף")
    assert dizengoff["street_id"] == 404


def test_main_roads_show_from_the_lowest_zoom(fixture_map: Path) -> None:
    roads = MapFile(fixture_map).features_at(34.785, 32.100, zoom=MIN_ZOOM)["roads"]

    assert [road["class"] for road in roads] == ["primary"]


def test_footpaths_and_buildings_show_only_close_up(fixture_map: Path) -> None:
    tiles = MapFile(fixture_map)

    assert "footway" not in [r["class"] for r in tiles.features_at(*FOOTPATH, zoom=13)["roads"]]
    assert "footway" in [r["class"] for r in tiles.features_at(*FOOTPATH, zoom=14)["roads"]]
    assert tiles.features_at(*BUILDING, zoom=13)["buildings"] == []
    assert len(tiles.features_at(*BUILDING, zoom=14)["buildings"]) == 1


def test_parks_beaches_water_and_sea(fixture_map: Path) -> None:
    tiles = MapFile(fixture_map)

    assert [p["class"] for p in tiles.features_at(*PARK, zoom=15)["parks"]] == ["park"]
    assert len(tiles.features_at(*BEACH, zoom=15)["beaches"]) == 1
    assert len(tiles.features_at(*POND, zoom=15)["water"]) == 1
    assert len(tiles.features_at(*SEA, zoom=15)["sea"]) == 1
    assert tiles.features_at(*INLAND, zoom=15)["sea"] == []


def test_leaves_out_things_the_map_does_not_draw(fixture_map: Path) -> None:
    features = MapFile(fixture_map).features_at(34.805, 32.060, zoom=15)

    # The power line is outside the city, so only the land outside the city is there.
    assert all(features[layer] == [] for layer in LAYERS - {"outside_city"})


def test_marks_the_land_outside_the_city(fixture_map: Path) -> None:
    tiles = MapFile(fixture_map)

    for zoom in (10, 15):
        assert len(tiles.features_at(*INLAND, zoom=zoom)["outside_city"]) == 1
    assert tiles.features_at(*DIZENGOFF, zoom=15)["outside_city"] == []
    assert tiles.features_at(*SEA, zoom=15)["outside_city"] == []


def test_draws_the_city_limit_on_land_only(fixture_map: Path) -> None:
    tiles = MapFile(fixture_map)
    west, south, east, _ = CITY

    assert len(tiles.features_at(east, 32.080, zoom=15)["city_limit"]) == 1
    assert len(tiles.features_at(34.780, south, zoom=15)["city_limit"]) == 1
    assert tiles.features_at(*DIZENGOFF, zoom=15)["city_limit"] == []
    # The boundary runs out to sea, but the line stops at the shore.
    assert tiles.features_at(west, 32.080, zoom=15, radius_m=10)["city_limit"] == []


def test_fixture_map_passes_the_checks(fixture_map: Path) -> None:
    assert check_map(fixture_map) == []
