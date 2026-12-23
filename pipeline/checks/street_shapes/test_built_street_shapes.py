"""Checks on the real street shapes, built from the OpenStreetMap extract, before publishing."""

import json
from pathlib import Path

from shapely.geometry import Point, shape

from derech_agav_pipeline.street_index.rows import read_rows

# The street index, which building the street shapes adds rows to for new streets.
STREET_INDEX = Path(__file__).parents[2] / "data/lookup/street-index.json"

# The neighborhoods, chosen and named by hand.
NEIGHBORHOODS = Path(__file__).parents[2] / "data/lookup/neighborhoods.json"

# The street shapes are loaded into memory on the phone, so they should stay small.
SIZE_BUDGET = 5_000_000


def test_fits_the_size_budget(built_streets: Path) -> None:
    assert built_streets.stat().st_size < SIZE_BUDGET


def test_has_the_city_s_streets(features: list[dict]) -> None:
    # Tel Aviv-Yafo has well over a thousand named streets.
    assert len(features) > 1000


def test_has_well_known_streets_with_english_names(features: list[dict]) -> None:
    by_name = {feature["properties"]["name"]: feature for feature in features}

    # Dizengoff Street, Rothschild Boulevard and Yefet Street in Jaffa, and a point on each.
    for hebrew, point in [
        ("דיזנגוף", (34.77428, 32.08449)),
        ("שדרות רוטשילד", (34.76876, 32.06266)),
        ("יפת", (34.75603, 32.05467)),
    ]:
        assert hebrew in by_name, f"{hebrew} is missing"
        street = by_name[hebrew]
        assert street["properties"]["name_en"], f"{hebrew} has no English name"
        # About 30 m, in degrees.
        assert shape(street["geometry"]).distance(Point(point)) < 0.0003


def test_leaves_out_the_neighbouring_towns(features: list[dict]) -> None:
    # Points in the middle of Ramat Gan, Givatayim, Bnei Brak and Holon, which are all
    # inside Tel Aviv-Yafo's bounding box or close to it, but outside the city.
    for town, point in [
        ("Ramat Gan", Point(34.8243, 32.0824)),
        ("Givatayim", Point(34.8105, 32.0710)),
        ("Bnei Brak", Point(34.8338, 32.0870)),
        ("Holon", Point(34.7790, 32.0158)),
    ]:
        # About 300 m, in degrees.
        near = [
            f["properties"]["name"]
            for f in features
            if shape(f["geometry"]).distance(point) < 0.003
        ]
        assert near == [], f"Streets in {town}: {near}"


def test_has_the_city_limit_with_the_city_inside_and_the_neighbouring_towns_outside(
    built_streets: Path,
) -> None:
    city = shape(json.loads(built_streets.read_text())["city"])

    # Dizengoff Square, Jaffa's clock tower and the beach at Gordon.
    for point in [(34.77428, 32.07786), (34.75240, 32.05510), (34.76705, 32.08300)]:
        assert city.contains(Point(point)), f"{point} should be inside the city"
    # The middle of Ramat Gan, Givatayim, Bnei Brak and Holon.
    for point in [(34.8243, 32.0824), (34.8105, 32.0710), (34.8338, 32.0870), (34.7790, 32.0158)]:
        assert not city.contains(Point(point)), f"{point} should be outside the city"


def test_every_street_has_a_shape(features: list[dict]) -> None:
    for feature in features:
        assert feature["geometry"]["type"] == "MultiLineString", feature["properties"]["name"]
        assert feature["geometry"]["coordinates"], feature["properties"]["name"]


def test_leaves_out_ramps_and_car_park_entrances(features: list[dict]) -> None:
    # Service roads with names that describe them: the Central Bus Station's ramps,
    # "Floor 1" and so on, and "Entrance to the car park".
    names = [f["properties"]["name"] for f in features]
    assert [n for n in names if n.startswith(("קומה ", "כניסה לחני"))] == []


def test_no_street_has_a_draft_row(features: list[dict]) -> None:
    rows = {row["name_osm"]: row for row in read_rows(STREET_INDEX)}
    names = [f["properties"]["name"] for f in features]
    drafts = [name for name in names if rows[name].get("draft")]

    assert drafts == [], (
        "Check these streets' draft rows in pipeline/data/lookup/street-index.json, fix the ID, "
        'the guide entry or the English name if they\'re wrong, and remove "draft"'
    )


def test_well_known_streets_are_in_their_neighborhoods(features: list[dict]) -> None:
    neighborhoods = {f["properties"]["name"]: f["properties"]["neighborhoods"] for f in features}

    assert neighborhoods["דיזנגוף"] == ["Old North"]
    assert neighborhoods["שדרות רוטשילד"] == ["Lev Tel Aviv"]
    assert "Old Jaffa" in neighborhoods["יפת"]


def test_nearly_every_street_with_a_story_is_in_a_neighborhood(features: list[dict]) -> None:
    with_story = {row["id"] for row in read_rows(STREET_INDEX) if row["story"] is not None}
    streets = [f["properties"] for f in features if f["properties"]["id"] in with_story]
    in_none = [street["name_en"] for street in streets if not street["neighborhoods"]]

    # The few that aren't are in a park, an industrial zone or just over the city line.
    assert len(in_none) < 20, f"In no neighborhood: {in_none}"


def test_every_neighborhood_has_streets(features: list[dict]) -> None:
    names = [neighborhood["name"] for neighborhood in json.loads(NEIGHBORHOODS.read_text())]
    used = {name for f in features for name in f["properties"]["neighborhoods"]}

    assert set(names) == used
    assert len(names) == len(set(names))
