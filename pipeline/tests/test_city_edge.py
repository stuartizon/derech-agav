from shapely.geometry import LineString, Point, box

from derech_agav_pipeline.map.city_edge import city_limit, outside_city

# A made-up map area, with the sea along its west side and the city on the coast.
AREA = box(0, 0, 10, 10)
SEA = box(0, 0, 2, 10)
CITY = box(1, 3, 5, 7)


def test_outside_is_the_land_beyond_the_city() -> None:
    outside = outside_city(AREA, CITY, SEA)

    assert outside.contains(Point(8, 5))
    assert outside.contains(Point(3, 9))
    assert not outside.contains(Point(3, 5))


def test_outside_leaves_the_sea_alone() -> None:
    outside = outside_city(AREA, CITY, SEA)

    assert not outside.intersects(Point(1, 9))
    assert outside.area == 100 - 20 - 12


def test_city_limit_follows_the_boundary_on_land() -> None:
    limit = city_limit(CITY, SEA)

    assert limit.distance(Point(5, 5)) == 0
    assert limit.distance(Point(3, 3)) == 0
    assert limit.distance(Point(3, 7)) == 0


def test_city_limit_stops_at_the_shore() -> None:
    limit = city_limit(CITY, SEA)

    # The boundary runs out to sea, as Tel Aviv-Yafo's does, but the line stops at the shore.
    assert not limit.intersects(LineString([(1, 0), (1, 10)]))
    assert limit.length < 4 + 4 + 3 + 3
