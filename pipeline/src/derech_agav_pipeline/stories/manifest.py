"""The manifest: the one small file on R2 that says which stories and map are current.

Every other file the app downloads is stored under its own SHA-256 and never changes, so the
manifest is the only file that does. The app checks it now and then, and new stories or a new map
reach it when the manifest points to them. Its address has the manifest's format number in it,
`app/manifest/v5.json`, so an app only ever reads a format it understands.

Its `stories` entry gives the stories file's SHA-256, which says where it is
(`app/stories/<sha256>.json`) and lets the app check what it downloads. Its `map` entry does the
same for the map's tiles (`app/map/<sha256>.pmtiles`), street shapes
(`app/street-shapes/<sha256>.geojson`) and style (`app/style/<sha256>.json`). The manifest's
format covers all of them, including what the app's code relies on in the tiles and the style,
such as the layers it colors in.
"""

import hashlib
import json
from collections.abc import Callable
from pathlib import Path

FORMAT = 5


def map_entry(
    style_path: Path, tiles: str | None, street_shapes: str | None, current: dict | None
) -> dict | None:
    """The manifest's `map` entry, with this style.

    [tiles] and [street_shapes] are the hashes of a map just built, or None to keep those the
    [current] manifest names, since the style is published without building the map again. None
    until a map has been built.
    """
    if tiles is None or street_shapes is None:
        published = (current or {}).get("map")
        if published is None:
            return None
        tiles, street_shapes = published["tiles"]["sha256"], published["street_shapes"]["sha256"]
    return {
        "tiles": {"sha256": tiles},
        "street_shapes": {"sha256": street_shapes},
        "style": {"sha256": hashlib.sha256(style_path.read_bytes()).hexdigest()},
    }


def write_manifest(stories_path: Path, out: Path, map: dict | None = None) -> dict:
    """Write a manifest pointing to this stories file and [map] entry. Returns it."""
    sha256 = hashlib.sha256(stories_path.read_bytes()).hexdigest()
    manifest = {"format": FORMAT, "stories": {"sha256": sha256}} | ({"map": map} if map else {})
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(manifest, indent=2) + "\n")
    return manifest


def missing_files(stories_path: Path, exists: Callable[[str], bool]) -> list[str]:
    """The file names of the stories' recordings and images that [exists] says aren't on R2, in
    order of story, then those of the groups' images."""
    file = json.loads(stories_path.read_text())
    names = [
        name
        for s in file["stories"]
        for name in (
            f"{s['recording']['sha256']}.{s['recording']['extension']}",
            *([f"{s['image']['key']}.webp"] if "image" in s else []),
        )
    ] + [f"{group['image']}.webp" for group in file.get("groups", [])]
    return [name for name in names if not exists(name)]
