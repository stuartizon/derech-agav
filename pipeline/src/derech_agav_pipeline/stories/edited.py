"""When each published story was last changed, for the review site to list them newest first.

The stories file holds only what the app needs, so these dates are kept in a file of their own,
beside the review site on R2. Each time the stories are published, a story whose text, recording,
picture or caption differs from the stories file published before it was changed then. The others
keep the date they had, or, with none yet, the time their recording was taken. Stories with neither
have no date.
"""

import json
from pathlib import Path


def edited_dates(
    stories: dict,
    recordings: dict,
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
        if before is not None and _changed(story, published.get(story["id"])):
            dates[key] = now
            continue
        date = (dates_before or {}).get(key) or recorded.get(key, {}).get("recorded_at")
        if date:
            dates[key] = date
    return dates


def write_edited_dates(
    stories_path: Path,
    recordings_path: Path,
    before_path: Path,
    dates_before_path: Path,
    now: str,
    out: Path,
) -> dict[str, str]:
    """Work out the dates from these files, those before only if they exist, and write `out`."""
    dates = edited_dates(
        json.loads(stories_path.read_text()),
        json.loads(recordings_path.read_text()),
        json.loads(before_path.read_text()) if before_path.exists() else None,
        json.loads(dates_before_path.read_text()) if dates_before_path.exists() else None,
        now,
    )
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(dates, separators=(",", ":")))
    return dates


def _changed(story: dict, before: dict | None) -> bool:
    """Whether the story is new, or its text, recording, picture or caption is different."""
    if before is None:
        return True
    picture = story.get("picture") or {}
    picture_before = before.get("picture") or {}
    return (
        story["text"] != before["text"]
        or story["recording"]["sha256"] != before["recording"]["sha256"]
        or picture.get("key") != picture_before.get("key")
        or picture.get("caption") != picture_before.get("caption")
    )
