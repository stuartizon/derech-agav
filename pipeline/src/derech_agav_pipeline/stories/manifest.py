"""The manifest: the one small file on R2 that says which stories file is current.

Every other file the app downloads is stored under its own SHA-256 and never changes, so the
manifest is the only file that does. The app checks it now and then, and a new stories file
reaches it when the manifest points to one. Its address has the manifest's format number in it,
`app/v2/manifest.json`, so an app only ever reads a format it understands. `base_url` is the
address every file the app downloads is under, each at a path made from its SHA-256, so the files
can move without a new app. The `stories` entry gives the stories file's SHA-256, which says
where it is and lets the app check what it downloads.
"""

import hashlib
import json
from collections.abc import Callable
from pathlib import Path

FORMAT = 2


def write_manifest(stories_path: Path, public_url: str, out: Path) -> dict:
    """Write a manifest pointing to this stories file, under R2's `public_url`. Returns it."""
    sha256 = hashlib.sha256(stories_path.read_bytes()).hexdigest()
    manifest = {"format": FORMAT, "base_url": public_url, "stories": {"sha256": sha256}}
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(manifest, indent=2) + "\n")
    return manifest


def missing_recordings(stories_path: Path, exists: Callable[[str], bool]) -> list[str]:
    """The file names of the stories' recordings that [exists] says aren't on R2, in order."""
    stories = json.loads(stories_path.read_text())["stories"]
    names = [f"{s['recording']['sha256']}.mp3" for s in stories]
    return [name for name in names if not exists(name)]
