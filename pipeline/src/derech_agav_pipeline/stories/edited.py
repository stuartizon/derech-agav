"""When each published story was last changed, for the review site to list them newest first.

The stories file holds only what the app needs, so these dates are kept in a file of their own,
beside the review site on R2. Each time the stories are published, a story whose text, recording or
image differs from the stories file published before it was changed then. The same take in another
file format isn't a change, nor is the same image in its smaller file. The others keep the
date they had, or, with none yet, the time their recording was taken. Stories with neither have no
date.
"""

import json
from pathlib import Path


def edited_dates(
    stories: dict,
    recordings: dict,
    images: dict,
    before: dict | None,
    dates_before: dict[str, str] | None,
    now: str,
) -> dict[str, str]:
    """Each story's date, by ID, from [before], the stories published until now, and their dates."""
    published = {story["id"]: story for story in (before or {"stories": []})["stories"]}
    recorded = recordings["recordings"]
    dates: dict[str, str] = {}
    for story in stories["stories"]:
        key = str(story["id"])
        if before is not None and _changed(
            story, published.get(story["id"]), images["images"].get(key, {})
        ):
            dates[key] = now
            continue
        date = (dates_before or {}).get(key) or recorded.get(key, {}).get("recorded_at")
        if date:
            dates[key] = date
    return dates


def write_edited_dates(
    stories_path: Path,
    recordings_path: Path,
    images_path: Path,
    before_path: Path,
    dates_before_path: Path,
    now: str,
    out: Path,
) -> dict[str, str]:
    """Work out the dates from these files, those before only if they exist, and write `out`."""
    dates = edited_dates(
        json.loads(stories_path.read_text()),
        json.loads(recordings_path.read_text()),
        json.loads(images_path.read_text()),
        json.loads(before_path.read_text()) if before_path.exists() else None,
        json.loads(dates_before_path.read_text()) if dates_before_path.exists() else None,
        now,
    )
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(dates, separators=(",", ":")))
    return dates


def _changed(story: dict, before: dict | None, listed: dict) -> bool:
    """Whether the story is new, or its text, recording or image is different. Its [listed] image
    gives both of its files."""
    if before is None:
        return True
    image = (story.get("image") or {}).get("key")
    image_before = (before.get("image") or {}).get("key")
    files = {listed.get("sha256"), listed.get("small_sha256")} - {None}
    recording, recording_before = story["recording"], before["recording"]
    # Stories files before format 5 don't give the extension: their recordings are all MP3s.
    same_format = recording.get("extension", "mp3") == recording_before.get("extension", "mp3")
    return (
        story["text"] != before["text"]
        or (same_format and recording["sha256"] != recording_before["sha256"])
        or (image != image_before and not {image, image_before} <= files)
    )
