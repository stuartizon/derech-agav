"""A web page for checking each story's image and its credit."""

import html


def review_page(stories: list[dict], built: dict[str, dict]) -> str:
    """A page listing every story with an image, with its image, credit and Commons page."""
    cards = []
    for story in stories:
        image = built.get(story["he_name"])
        if image is None:
            continue
        credit = image["credit"]
        src = f"../app/pictures/{_e(image['sha256'])}.webp"
        about = (
            f"{_e(credit['author'])}, {_e(credit['licence'])}. "
            f'<a href="{_e(credit["source"])}">On Commons</a>'
        )
        cards.append(
            f'<article><img src="{src}" alt="" loading="lazy"><h2>{_e(story["name"])}</h2>'
            f"<p>{_e(story['he_name'])}</p><p>{about}</p></article>"
        )
    return f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Story images</title>
<style>
body {{ margin: 0; padding: 16px; background: #F7EEDC; color: #1E2A3A; font: 15px/1.4 sans-serif; }}
main {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 16px; }}
article {{ background: #fff; border-radius: 16px; padding: 10px; }}
img {{ width: 100%; aspect-ratio: 1; border-radius: 14px; display: block; }}
h2 {{ font-size: 16px; margin: 8px 0 2px; }} p {{ margin: 2px 0; font-size: 13px; }}
</style></head><body>
<h1>Story images</h1>
<p>{len(cards)} of {len(stories)} stories have an image.</p>
<main>{"".join(cards)}</main>
</body></html>
"""


def _e(text: str) -> str:
    return html.escape(text, quote=True)
