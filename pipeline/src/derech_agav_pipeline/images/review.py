"""A web page for reviewing the pictures a branch adds or changes, before they're published.

It shows each picture that's new, replaced or has a new caption or credit since an earlier list of
images, usually main's, with its story and what the app says under it. A replaced picture has the
old one beside it. Each is also shown as the small circle the app uses, where a detail can get lost.
The page is one file, with no scripts, and shows the pictures from where they're stored.
"""

from collections.abc import Mapping
from html import escape

STYLE = """
body { margin: 0 auto; max-width: 72rem; padding: 1rem; background: #F7EEDC; color: #1E2A3A;
  font: 16px/1.5 system-ui, sans-serif; }
h1 { font-size: 1.5rem; margin: 0.5rem 0; }
main { display: grid; grid-template-columns: repeat(auto-fill, minmax(20rem, 1fr)); gap: 1rem; }
article { background: white; border-radius: 12px; padding: 1rem; }
h2 { font-size: 1.15rem; margin: 0.5rem 0 0; }
p { margin: 0.25rem 0; }
img { display: block; }
.picture { width: 100%; aspect-ratio: 1; border-radius: 12px; }
.small { display: flex; align-items: end; gap: 1rem; margin-top: 0.75rem; color: #5b6573;
  font-size: 0.9rem; }
.circle { width: 56px; height: 56px; border-radius: 50%; }
.before { width: 7rem; height: 7rem; border-radius: 8px; }
.number { color: #5b6573; font-weight: normal; margin-left: 0.5rem; }
.mark { background: #E0408A; color: white; border-radius: 999px; padding: 0 0.6rem;
  font-size: 0.8rem; margin-left: 0.5rem; vertical-align: middle; }
"""
MARKS = {"New": "new", "Replaced": "replaced", "New words": "with new words"}


def review_page(stories: list[dict], images: Mapping[str, dict], before: Mapping[str, dict]) -> str:
    """The page, for the images, by story number, that differ from those before."""
    names = {str(story["id"]): story["name"] for story in stories}
    changed = {
        story: mark for story, image in images.items() if (mark := _mark(image, before.get(story)))
    }
    marks = list(changed.values())
    counts = [f"{marks.count(mark)} {words}" for mark, words in MARKS.items() if mark in marks]
    articles = "\n".join(
        _article(story, names[story], images[story], before.get(story), mark)
        for story, mark in changed.items()
    )
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex">
<title>New pictures</title>
<style>{STYLE}</style>
</head>
<body>
<h1>New pictures</h1>
<p>{", ".join(counts) or "No pictures changed"}.</p>
<main>
{articles}
</main>
</body>
</html>
"""


def _mark(image: dict, before: dict | None) -> str | None:
    """What changed about the image, or None if nothing did."""
    if before is None:
        return "New"
    # A list from before images had hashes doesn't say which picture it means.
    if image["sha256"] != before.get("sha256", image["sha256"]):
        return "Replaced"
    return "New words" if _words(image) != _words(before) else None


def _words(image: dict) -> str:
    """What the app says under the picture: its caption, or else its credit."""
    return image.get("caption") or f"{image['author']}, {image['licence']}"


def _article(story: str, name: str, image: dict, before: dict | None, mark: str) -> str:
    url = _url(image)
    old = (
        f'<img class="before" src="{_url(before)}" alt="" loading="lazy"> before'
        if before and mark == "Replaced"
        else ""
    )
    return f"""<article>
<img class="picture" src="{url}" alt="{escape(name)}" loading="lazy">
<h2>{escape(name)}<span class="number">#{story}</span><span class="mark">{mark}</span></h2>
<p>{escape(_words(image))}</p>
<div class="small"><img class="circle" src="{url}" alt="" loading="lazy">{old}</div>
</article>"""


def _url(image: dict) -> str:
    return f"/app/images/{escape(image['sha256'])}.webp"
