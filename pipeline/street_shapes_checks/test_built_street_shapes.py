"""Checks on the real street shapes, built from the OpenStreetMap extract, before publishing."""

from pathlib import Path

from shapely.geometry import Point, shape

from derech_agav_pipeline.streets_file import read_rows

# The streets file, which building the street shapes adds rows to for new streets.
STREETS_FILE = Path(__file__).parents[1] / "processed/streets.json"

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


def test_every_street_has_its_ways_and_a_shape(features: list[dict]) -> None:
    for feature in features:
        assert feature["properties"]["osm_way_ids"], feature["properties"]["name"]
        assert feature["geometry"]["type"] == "MultiLineString"


def test_leaves_out_ramps_and_car_park_entrances(features: list[dict]) -> None:
    # Service roads with names that describe them: the Central Bus Station's ramps,
    # "Floor 1" and so on, and "Entrance to the car park".
    names = [f["properties"]["name"] for f in features]
    assert [n for n in names if n.startswith(("קומה ", "כניסה לחני"))] == []


def test_every_street_has_a_checked_row(features: list[dict]) -> None:
    rows = {row["street"]: row for row in read_rows(STREETS_FILE)}
    names = [f["properties"]["name"] for f in features]
    matches = {
        name: (rows[name]["id_matched_by"], rows[name]["guide_entry_matched_by"]) for name in names
    }
    to_check = [name for name in names if "to check" in matches[name]]

    assert to_check == [], (
        "Check these streets' new rows in pipeline/processed/streets.json: fix the ID or the "
        "guide entry if they're wrong, and set id_matched_by and guide_entry_matched_by "
        'to "checked"'
    )
