"""Our own English street names and street IDs, written into the extract the map is built from.

The map labels each street with its `name:en` tag. OpenStreetMap's English names are often
wrong or missing, so before the tiles are built, every street in the street index gets the
English name from its row instead, so the label on the map is the same name the players and the
street picker show. A street is matched by its Hebrew name, as in the street shapes, so a street
of the same name just over the city line gets the same English name. A row with no English
name, a numbered street's, takes both OpenStreetMap's English and Hebrew names away, as the map
would label the street with its Hebrew name instead. Streets with no row, such as motorways, keep
OpenStreetMap's.

The ways of each street in the street shapes also get the street's ID, in a `street_id` tag,
as the app colors in the streets you've walked by ID. Only those ways, so a street of the same
name in the next town isn't colored in with the one in the city, and each place with the same
name in the city gets its own row's ID.
"""

from pathlib import Path

import osmium
import osmium.filter
from osmium.osm import WAY, Way

from ..street_index.rows import place_rows, read_rows, street_name
from ..street_shapes.build import read_city, read_streets


def name_streets(osm_path: Path, index_path: Path, out_path: Path) -> int:
    """Copy the extract at `osm_path` to `out_path` with our English street names and IDs.

    Returns how many ways were given our name.
    """
    rows = read_rows(index_path)
    names = {row["name_osm"]: row["name_en"] for row in rows}
    ids = place_rows(rows)
    street_ids = {
        way_id: ids[street.name, street.place]["id"]
        for street in read_streets(osm_path, read_city(osm_path))
        if (street.name, street.place) in ids
        for way_id in street.osm_way_ids
    }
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
            if names[name]:
                tags["name:en"] = names[name]
                named += 1
            else:
                del tags["name"]
            if way.id in street_ids:
                tags["street_id"] = str(street_ids[way.id])
            writer.add_way(way.replace(tags=tags))
    return named
