"""A web page for checking each story's picture, its credit and the Wikidata entry it's from."""

import html


def review_page(stories: list[dict], pictures: dict[str, dict]) -> str:
    """A page listing every story that's been looked up, with its picture or "No picture"."""
    cards = []
    found = 0
    for story in stories:
        result = pictures.get(story["he_name"])
        if result is None:
            continue
        picture = result["picture"]
        wikidata = result["wikidata"]
        link = (
            f'<a href="https://www.wikidata.org/wiki/{_e(wikidata)}">{_e(wikidata)}</a>'
            if wikidata
            else "No Wikidata entry"
        )
        if picture:
            found += 1
            credit = picture["credit"]
            src = f"../app/pictures/{_e(picture['sha256'])}.webp"
            image = f'<img src="{src}" alt="" loading="lazy">'
            about = (
                f"{_e(credit['author'])}, {_e(credit['licence'])}. "
                f'<a href="{_e(credit["source"])}">On Commons</a>'
            )
        else:
            image = '<div class="none">No picture</div>'
            about = "No picture"
        cards.append(
            f"<article>{image}<h2>{_e(story['name'])}</h2><p>{link}</p><p>{about}</p></article>"
        )
    return f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Story pictures</title>
<style>
body {{ margin: 0; padding: 16px; background: #F7EEDC; color: #1E2A3A; font: 15px/1.4 sans-serif; }}
main {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 16px; }}
article {{ background: #fff; border-radius: 16px; padding: 10px; }}
img, .none {{ width: 100%; aspect-ratio: 1; border-radius: 14px; display: block; }}
.none {{ background: #eee6d4; display: grid; place-items: center; color: #5b6572; }}
h2 {{ font-size: 16px; margin: 8px 0 2px; }} p {{ margin: 2px 0; font-size: 13px; }}
</style></head><body>
<h1>Story pictures</h1>
<p>{found} of {len(cards)} stories have a picture.</p>
<main>{"".join(cards)}</main>
</body></html>
"""


def _e(text: str) -> str:
    return html.escape(text, quote=True)
