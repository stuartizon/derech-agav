"""Wikidata and Wikimedia Commons, through their APIs."""

import html
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

# Wikimedia asks every client to say who it is, and limits those that don't.
USER_AGENT = "DerechAgavPipeline/1.0 (https://github.com/stuartizon/derech-agav)"

# The width of the picture to download, before it's cropped: enough to crop a face from.
_WIDTH = 1280


class WikimediaError(Exception):
    """Wikidata or Commons answered with an error, not what was asked for."""


class Wikimedia:
    """Searches Wikidata, reads its entries, and reads and downloads files from Commons."""

    def search(self, text: str, language: str) -> list[str]:
        """The IDs of the Wikidata entries whose names best match the text, best first."""
        found = self._api(
            "www.wikidata.org",
            action="wbsearchentities",
            search=text,
            language=language,
            uselang="en",
            limit=5,
        )
        return [result["id"] for result in found["search"]]

    def entities(self, ids: list[str]) -> dict[str, dict]:
        """These Wikidata entries, by ID, with their English labels, descriptions and claims."""
        entities = {}
        for start in range(0, len(ids), 50):
            found = self._api(
                "www.wikidata.org",
                action="wbgetentities",
                ids="|".join(ids[start : start + 50]),
                props="labels|descriptions|claims",
                languages="en",
            )
            entities.update(found["entities"])
        return entities

    def files(self, names: list[str]) -> dict[str, dict]:
        """These Commons files, by the names given: where to download each from, its page,
        licence and author. A file Commons doesn't have is left out."""
        found_files = {}
        for start in range(0, len(names), 50):
            batch = names[start : start + 50]
            found = self._api(
                "commons.wikimedia.org",
                action="query",
                titles="|".join(f"File:{name}" for name in batch),
                prop="imageinfo",
                iiprop="url|extmetadata",
                iiurlwidth=_WIDTH,
                redirects=1,
            )["query"]
            # Commons answers with each title as it spells it, with spaces, not underscores, and
            # under its new name if it has been renamed, so each is traced back to the name given.
            asked = {n["to"]: n["from"] for n in found.get("normalized", [])}
            asked |= {r["to"]: asked.get(r["from"], r["from"]) for r in found.get("redirects", [])}
            for page in found["pages"].values():
                if "imageinfo" not in page:
                    continue
                title = asked.get(page["title"], page["title"])
                found_files[title.removeprefix("File:")] = _file(page["imageinfo"][0])
        return found_files

    def download(self, url: str) -> bytes:
        """The file at this address."""
        return self._get(url)

    def _api(self, host: str, **params: object) -> dict:
        query = urllib.parse.urlencode({**params, "format": "json"})
        found = json.loads(self._get(f"https://{host}/w/api.php?{query}"))
        if "error" in found:
            error = found["error"]
            raise WikimediaError(f"{host} said: {error.get('code')}: {error.get('info')}")
        return found

    def _get(self, url: str) -> bytes:
        request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
        for attempt in range(12):
            try:
                with urllib.request.urlopen(request, timeout=60) as response:
                    return response.read()
            except urllib.error.HTTPError as error:
                if error.code not in (429, 500, 502, 503, 504):
                    raise
                wait = int(error.headers.get("Retry-After") or 0) or 10 * (attempt + 1)
            except (urllib.error.URLError, TimeoutError) as error:
                wait = 10 * (attempt + 1)
                print(f"Retrying {url}: {error}", file=sys.stderr)
            time.sleep(wait)
        raise RuntimeError(f"Wikimedia kept refusing {url}")


def _file(info: dict) -> dict:
    meta = {key: value.get("value") for key, value in info.get("extmetadata", {}).items()}
    return {
        "url": info.get("thumburl") or info["url"],
        "page": info["descriptionurl"],
        "licence": meta.get("LicenseShortName"),
        "licence_url": meta.get("LicenseUrl"),
        "author": _text(meta.get("Artist")) or _text(meta.get("Credit")) or "Unknown",
    }


def _text(markup: str | None) -> str:
    """Commons' HTML credit as plain text, with any repeat of the same words dropped."""
    text = html.unescape(re.sub(r"<[^>]+>", " ", markup or ""))
    text = re.sub(r"\s+", " ", text).strip()
    return re.sub(r"^(.+?) ?\1$", r"\1", text)
