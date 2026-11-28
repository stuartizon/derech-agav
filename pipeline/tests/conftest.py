from pathlib import Path

import pytest

from derech_agav_pipeline.map.build import build_map

from .osm_fixture import write_fixture


@pytest.fixture(scope="session")
def fixture_map(tmp_path_factory: pytest.TempPathFactory) -> Path:
    """The map built from the fixture extract."""
    workdir = tmp_path_factory.mktemp("map")
    osm = workdir / "fixture.osm.pbf"
    write_fixture(osm)
    out = workdir / "tel-aviv.pmtiles"
    build_map(osm, out)
    return out
