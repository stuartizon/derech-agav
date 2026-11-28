"""Checks on the map style in map-style/, which the app loads from its assets."""

import json
from pathlib import Path
from typing import Any

import pytest

from derech_agav_pipeline.map.tiles import MapFile

REPO = Path(__file__).parents[2]
STYLE_DIR = REPO / "map-style"
COMMITTED_MAP = REPO / "app/src/main/assets/map/tel-aviv.pmtiles"

SAND = "#F7EEDC"
LIGHT_SEA = "#7FB8E6"
INK = "#1E2A3A"
WHITE = "#FFFFFF"


@pytest.fixture(scope="module")
def style() -> dict[str, Any]:
    return json.loads((STYLE_DIR / "style.json").read_text())


def layer(style: dict[str, Any], layer_id: str) -> dict[str, Any]:
    return next(item for item in style["layers"] if item["id"] == layer_id)


def test_reads_the_bundled_map_and_glyphs(style: dict[str, Any]) -> None:
    assert style["version"] == 8
    assert style["sources"] == {
        "tel-aviv": {
            "type": "vector",
            "url": "pmtiles://asset://map/tel-aviv.pmtiles",
            "attribution": "© OpenStreetMap contributors",
        }
    }
    assert style["glyphs"] == "asset://glyphs/{fontstack}/{range}.pbf"
    assert "sprite" not in style


def test_every_layer_draws_a_layer_in_the_map(style: dict[str, Any]) -> None:
    map_layers = MapFile(COMMITTED_MAP).layers
    for item in style["layers"]:
        if item["type"] != "background":
            assert item["source"] == "tel-aviv"
            assert item["source-layer"] in map_layers, item["id"]


def test_every_font_has_glyphs(style: dict[str, Any]) -> None:
    fonts = {
        font for item in style["layers"] for font in item.get("layout", {}).get("text-font", [])
    }
    assert fonts
    for font in fonts:
        assert (STYLE_DIR / "glyphs" / font / "0-255.pbf").exists(), font
        assert (STYLE_DIR / "glyphs" / font / "1280-1535.pbf").exists(), font


def test_uses_the_palette(style: dict[str, Any]) -> None:
    assert layer(style, "background")["paint"]["background-color"] == SAND
    assert layer(style, "sea")["paint"]["fill-color"] == LIGHT_SEA
    assert layer(style, "water")["paint"]["fill-color"] == LIGHT_SEA
    assert layer(style, "streets")["paint"]["line-color"] == WHITE
    labels = layer(style, "street-labels")["paint"]
    assert labels["text-color"] == INK
    assert labels["text-halo-color"] == WHITE


def test_labels_streets_in_english_falling_back_to_hebrew(style: dict[str, Any]) -> None:
    labels = layer(style, "street-labels")

    assert labels["source-layer"] == "roads"
    assert labels["layout"]["text-field"] == ["coalesce", ["get", "name_en"], ["get", "name"]]
    assert labels["layout"]["symbol-placement"] == "line"


def test_draws_sea_then_land_cover_then_streets_then_labels(style: dict[str, Any]) -> None:
    order = [item["id"] for item in style["layers"]]

    assert order[0] == "background"
    assert order.index("sea") < order.index("green") < order.index("streets")
    assert order[-1] == "street-labels"
