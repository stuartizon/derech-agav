"""Our own English street names, written into the extract the map is built from.

The map labels each street with its `name:en` tag. OpenStreetMap's English names are often
wrong or missing, so before the tiles are built, every street in the street index gets the
English name from its row instead, so the label on the map is the same name the players and the
street picker show. A street is matched by its Hebrew name, as in the street shapes, so a street
of the same name just over the city line gets the same English name. Its Hebrew name is written
as the street shapes spell it, with plain quote marks, so the app can color it in by that name.
A row with no English name, such as a numbered street's, takes OpenStreetMap's away. Streets
with no row, such as motorways, keep OpenStreetMap's.
"""

from pathlib import Path

import osmium
import osmium.filter
from osmium.osm import WAY, Way

from ..street_index.rows import read_rows, street_name


def name_streets(osm_path: Path, index_path: Path, out_path: Path) -> int:
    """Copy the extract at `osm_path` to `out_path` with our English street names.

    Returns how many ways were given our name.
    """
    names = {row["name_osm"]: row["name_en"] for row in read_rows(index_path)}
    named = 0
    with osmium.SimpleWriter(str(out_path), overwrite=True) as writer:
        # Only highways come through to Python; everything else goes straight to the writer.
        ways = (
            osmium.FileProcessor(str(osm_path))
            .with_filter(osmium.filter.EntityFilter(WAY))
            .with_filter(osmium.filter.KeyFilter("highway"))
            .handler_for_filtered(writer)
        )
        for way in ways:
            assert isinstance(way, Way)
            osm_name = way.tags.get("name")
            name = street_name(osm_name) if osm_name else None
            if name is None or name not in names:
                writer.add_way(way)
                continue
            tags = {tag.k: tag.v for tag in way.tags if tag.k != "name:en"}
            tags["name"] = name
            if names[name]:
                tags["name:en"] = names[name]
                named += 1
            writer.add_way(way.replace(tags=tags))
    return named
