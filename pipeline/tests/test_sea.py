from shapely.geometry import LineString, Point, box

from derech_agav_pipeline.map.sea import sea_from_coastlines

AREA = box(0, 0, 10, 10)


def test_sea_is_on_the_right_of_the_coastline() -> None:
    # Running south, land is on the left (east) and sea on the right (west).
    sea = sea_from_coastlines([LineString([(5, 12), (5, -2)])], AREA)

    assert sea.contains(Point(2, 5))
    assert not sea.contains(Point(8, 5))
    assert sea.area == 50


def test_sea_follows_a_coastline_split_into_several_ways() -> None:
    ways = [LineString([(5, 12), (4, 5)]), LineString([(4, 5), (5, -2)])]

    sea = sea_from_coastlines(ways, AREA)

    assert sea.contains(Point(2, 5))
    assert not sea.contains(Point(8, 5))


def test_an_island_is_not_sea() -> None:
    coast = LineString([(5, 12), (5, -2)])
    # Islands are closed anticlockwise ways, with land on the left (inside).
    island = LineString([(1, 1), (3, 1), (3, 3), (1, 3), (1, 1)])

    sea = sea_from_coastlines([coast, island], AREA)

    assert not sea.contains(Point(2, 2))
    assert sea.contains(Point(2, 5))


def test_no_coastline_means_no_sea() -> None:
    assert sea_from_coastlines([], AREA).is_empty


def test_coastline_outside_the_area_is_ignored() -> None:
    sea = sea_from_coastlines([LineString([(20, 12), (20, -2)])], AREA)

    assert sea.is_empty
