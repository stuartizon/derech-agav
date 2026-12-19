"""Checks on the map style, which the app draws the map's tiles with."""

import json
from pathlib import Path
from typing import Any

import pytest

from derech_agav_pipeline.map.build import LAYERS

STYLE = Path(__file__).parents[2] / "src/derech_agav_pipeline/map/style.json"

# The map's colours, from the design canvas and listed in docs/product.md.
LAND = "#F3E4C4"
LIGHT_SEA = "#7FB8E6"
BEACH = "#F9D98A"
PARK = "#A9D59A"
STREET_CASING = "#E2CC9F"
INK = "#1E2A3A"
WHITE = "#FFFFFF"
SAND = "#F7EEDC"
PINK = "#E0408A"
WALKED_PINK = "#F8BBD7"


@pytest.fixture(scope="module")
def style() -> dict[str, Any]:
    return json.loads(STYLE.read_text())


def layer(style: dict[str, Any], layer_id: str) -> dict[str, Any]:
    return next(item for item in style["layers"] if item["id"] == layer_id)


def test_reads_the_bundled_map(style: dict[str, Any]) -> None:
    assert style["version"] == 8
    assert style["sources"] == {
        "tel-aviv": {
            "type": "vector",
            "url": "pmtiles://asset://map/tel-aviv.pmtiles",
            "attribution": "© OpenStreetMap contributors",
        }
    }
    # Labels are drawn from the font files in font-faces, so there are no pre-built glyphs.
    assert "glyphs" not in style
    assert "sprite" not in style


def test_every_layer_draws_a_layer_in_the_map(style: dict[str, Any]) -> None:
    for item in style["layers"]:
        if item["type"] != "background":
            assert item["source"] == "tel-aviv"
            assert item["source-layer"] in LAYERS, item["id"]


def test_every_font_is_read_from_a_font_file(style: dict[str, Any]) -> None:
    fonts = {
        font for item in style["layers"] for font in item.get("layout", {}).get("text-font", [])
    }
    assert fonts
    for font in fonts:
        # The app's build copies the font into its assets, and MapAssetsTest checks it's there.
        assert style["font-faces"][font] == f"asset://fonts/{font}.ttf"


def test_uses_the_palette(style: dict[str, Any]) -> None:
    assert layer(style, "background")["paint"]["background-color"] == LAND
    assert layer(style, "sea")["paint"]["fill-color"] == LIGHT_SEA
    assert layer(style, "water")["paint"]["fill-color"] == LIGHT_SEA
    assert layer(style, "beaches")["paint"]["fill-color"] == BEACH
    assert layer(style, "parks")["paint"]["fill-color"] == PARK
    assert layer(style, "streets")["paint"]["line-color"] == WHITE
    assert layer(style, "street-casings")["paint"]["line-color"] == STREET_CASING
    assert layer(style, "visited-streets")["paint"]["line-color"] == WALKED_PINK
    labels = layer(style, "street-labels")["paint"]
    assert labels["text-color"] == INK
    assert labels["text-halo-color"] == WHITE


def test_labels_streets_in_english_falling_back_to_hebrew(style: dict[str, Any]) -> None:
    labels = layer(style, "street-labels")

    assert labels["source-layer"] == "roads"
    assert labels["layout"]["text-field"] == ["coalesce", ["get", "name_en"], ["get", "name"]]
    assert labels["layout"]["symbol-placement"] == "line"


def test_fades_the_land_outside_the_city(style: dict[str, Any]) -> None:
    outside = layer(style, "outside-city")

    assert outside["source-layer"] == "outside_city"
    assert outside["type"] == "fill"
    assert outside["paint"]["fill-color"] == SAND
    assert 0.4 <= outside["paint"]["fill-opacity"] <= 0.7


def test_draws_the_city_limit_in_dashed_pink_on_white(style: dict[str, Any]) -> None:
    halo = layer(style, "city-limit-halo")
    limit = layer(style, "city-limit")

    assert halo["source-layer"] == limit["source-layer"] == "city_limit"
    assert halo["paint"]["line-color"] == WHITE
    assert limit["paint"]["line-color"] == PINK
    assert "line-dasharray" in limit["paint"]
    assert halo["paint"]["line-width"] > limit["paint"]["line-width"]


def test_draws_sea_then_land_cover_then_streets_then_labels(style: dict[str, Any]) -> None:
    order = [item["id"] for item in style["layers"]]

    assert order[0] == "background"
    land_cover = [order.index("sea"), order.index("beaches"), order.index("parks")]
    assert land_cover == sorted(land_cover)
    assert land_cover[-1] < order.index("streets") < order.index("street-labels")


def test_fades_everything_outside_the_city_then_draws_its_limit_on_top(
    style: dict[str, Any],
) -> None:
    order = [item["id"] for item in style["layers"]]

    # The fade goes over the street names too, so names outside the city fade as well.
    assert order[-4:] == ["street-labels", "outside-city", "city-limit-halo", "city-limit"]


def test_colors_in_streets_the_app_names_by_id_over_the_streets_under_them(
    style: dict[str, Any],
) -> None:
    order = [item["id"] for item in style["layers"]]
    streets = layer(style, "streets")

    colored = layer(style, "visited-streets")

    # One color for every visited street, the one you're on included.
    assert "current-street" not in order
    assert order.index("streets") + 1 == order.index("visited-streets")
    # The app fills in the IDs of the streets you've walked; until then they match no street.
    assert colored["filter"] == [*streets["filter"], ["in", ["get", "street_id"], ["literal", []]]]
    assert colored["paint"]["line-width"] == streets["paint"]["line-width"]


def test_leaves_streets_named_only_with_a_number_unlabelled(style: dict[str, Any]) -> None:
    labels = layer(style, "street-labels")
    label = labels["layout"]["text-field"]

    # Unnamed streets carry a municipal number such as "1063", which means nothing to a walker.
    # Style expressions have no regex, so a label that converts to a number is the test for it.
    assert labels["filter"][0] == "all"
    assert ["==", ["to-number", label, -1], -1] in labels["filter"][1:]
