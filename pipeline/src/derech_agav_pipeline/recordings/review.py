"""A web page for reviewing the recorded stories, to listen to them in a browser.

It lists every recorded story with its audio, the text the app shows and the text it was
recorded from. Takes the recording step's check still found problems in come first, with what
was written and what was heard, then the rest, newest take first, so a branch's latest takes are
easy to find. The stories new or re-taken since an earlier list of recordings, usually main's,
are marked. Recordings from before takes were timed come after, those new or re-taken first. The
page is one file, with no scripts, and plays the recordings from where they're stored.
"""

from collections.abc import Mapping
from datetime import datetime
from html import escape
from zoneinfo import ZoneInfo

from ..street_guide.spoken import opened_text, spoken_text

STYLE = """
body { margin: 0 auto; max-width: 46rem; padding: 1rem; background: #F7EEDC; color: #1E2A3A;
  font: 16px/1.5 system-ui, sans-serif; }
h1 { font-size: 1.5rem; margin: 0.5rem 0; }
article { background: white; border-radius: 12px; padding: 0.75rem 1rem; margin: 0.75rem 0; }
h2 { font-size: 1.15rem; margin: 0; }
.he { color: #5b6573; font-weight: normal; margin-left: 0.5rem; }
.mark { background: #E0408A; color: white; border-radius: 999px; padding: 0 0.6rem;
  font-size: 0.8rem; margin-left: 0.5rem; vertical-align: middle; }
audio { width: 100%; margin: 0.5rem 0; }
summary { cursor: pointer; color: #1F4E86; }
.spoken { font-size: 1.05rem; }
.when { color: #5b6573; font-size: 0.9rem; margin: 0.25rem 0 0; }
.problems { color: #B3261E; margin: 0.25rem 0; padding-left: 1.25rem; }
"""
ISRAEL = ZoneInfo("Asia/Jerusalem")


def review_page(
    entries: list[dict],
    pointed: Mapping[str, str | None],
    recordings: Mapping[str, dict],
    before: Mapping[str, dict],
) -> str:
    """The page, for the recordings, by story ID, marking those new or re-taken since before."""
    by_id = {str(entry["id"]): entry for entry in entries}

    def mark(story: str) -> str:
        if story not in before:
            return "New"
        if before[story]["sha256"] != recordings[story]["sha256"]:
            return "Re-taken"
        return ""

    order = {"New": 0, "Re-taken": 1, "": 2}

    def newest_first(entry: dict) -> tuple:
        story = str(entry["id"])
        recorded_at = recordings[story].get("recorded_at")
        ago = -datetime.fromisoformat(recorded_at).timestamp() if recorded_at else 0.0
        flagged = bool(recordings[story].get("problems"))
        return (not flagged, recorded_at is None, ago, order[mark(story)], entry["name"])

    stories = sorted((by_id[story] for story in recordings if story in by_id), key=newest_first)
    changed = sum(1 for entry in stories if mark(str(entry["id"])))
    articles = "\n".join(
        _article(entry, pointed, recordings[str(entry["id"])], mark(str(entry["id"])))
        for entry in stories
    )
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Recorded stories</title>
<style>{STYLE}</style>
</head>
<body>
<h1>Recorded stories</h1>
<p>{len(stories)} stories, {changed} new or re-taken.</p>
{articles}
</body>
</html>
"""


def _file(recording: dict) -> str:
    """The recording's file on R2 that the app plays: its Opus, or its MP3 if it has none."""
    if "opus_sha256" in recording:
        return f"{recording['opus_sha256']}.ogg"
    return f"{recording['sha256']}.mp3"


def _article(entry: dict, pointed: Mapping[str, str | None], recording: dict, mark: str) -> str:
    minutes, seconds = divmod(round(recording["seconds"]), 60)
    badge = f'<span class="mark">{mark}</span>' if mark else ""
    when = (
        f'<p class="when">Recorded {_israel_time(recording["recorded_at"])}</p>'
        if "recorded_at" in recording
        else ""
    )
    problems = "".join(
        f"<li>Written {escape(p['written'])}, heard {escape(p['heard'])}</li>"
        for p in recording.get("problems", [])
    )
    listed = f'<ul class="problems">{problems}</ul>' if problems else ""
    return f"""<article>
<h2><span class="name">{escape(entry["name"])}</span><span class="he" lang="he" dir="rtl">\
{escape(entry["he_name"])}</span>{badge}</h2>
{when}
{listed}
<audio controls preload="none" src="/app/audio/{escape(_file(recording))}"></audio>
<details><summary>Text, {minutes}:{seconds:02d}</summary>
<p class="text">{escape(opened_text(entry))}</p>
<p><strong>Spoken</strong></p>
<div class="spoken">{escape(spoken_text(entry, pointed))}</div>
</details>
</article>"""


def _israel_time(recorded_at: str) -> str:
    """When a take was recorded, in Israel, such as 12 Dec, 09:41."""
    when = datetime.fromisoformat(recorded_at).astimezone(ISRAEL)
    return f"{when.day} {when:%b, %H:%M}"
