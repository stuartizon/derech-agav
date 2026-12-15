"""Throwaway: search Wikidata for every story and count which have a picture."""
import concurrent.futures, json, pathlib, re, sys, time, urllib.error, urllib.parse, urllib.request

UA = "DerechAgavPictures/0.1 (https://github.com/stuartizon/derech-agav)"
OUT = pathlib.Path("trial/out")
NAMEISH = {"Q202444", "Q101352", "Q4167410", "Q13442814", "Q12308941", "Q11879590", "Q3409032", "Q4167836"}


def get(host, params):
    url = f"https://{host}/w/api.php?" + urllib.parse.urlencode({**params, "format": "json"})
    for attempt in range(8):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=30) as r:
                time.sleep(0.2)
                return json.load(r)
        except (urllib.error.URLError, TimeoutError) as e:
            print("retry", host, getattr(e, "code", e), file=sys.stderr)
            time.sleep(10 + attempt * 15)
    raise SystemExit("gave up")


def claims(e, p):
    out = []
    for c in e.get("claims", {}).get(p, []):
        v = c["mainsnak"].get("datavalue", {}).get("value")
        out.append(v.get("time", v.get("id")) if isinstance(v, dict) else v)
    return out


def hebrew(he):
    he = re.sub(r"[֑-ׇ]", "", he)
    if "," in he:
        surname, given = [s.strip() for s in he.split(",", 1)]
        he = f"{given} {surname}"
    return he


def search(q, lang):
    return [r["id"] for r in get("www.wikidata.org", dict(action="wbsearchentities", search=q, language=lang, uselang="en", limit=5))["search"]]


def main():
    entries = json.load(open("pipeline/processed/street-guide.en.json"))["entries"]
    OUT.mkdir(parents=True, exist_ok=True)
    def one(e):
        ids = list(dict.fromkeys(search(e["name"], "en") + search(hebrew(e["he_name"]), "he")))
        ents = get("www.wikidata.org", dict(action="wbgetentities", ids="|".join(ids), props="labels|descriptions|claims", languages="en"))["entities"] if ids else {}
        cands = []
        for i in ids:
            x = ents.get(i, {})
            kinds = claims(x, "P31")
            if NAMEISH & set(kinds):
                continue
            cands.append(dict(id=i, label=x.get("labels", {}).get("en", {}).get("value"), desc=x.get("descriptions", {}).get("en", {}).get("value"),
                              human="Q5" in kinds, born=(claims(x, "P569") or [None])[0], image=(claims(x, "P18") or [None])[0]))
        first_image = next((c for c in cands if c["image"]), None)
        if first_image:
            info = get("commons.wikimedia.org", dict(action="query", titles="File:" + first_image["image"], prop="imageinfo", iiprop="extmetadata"))
            page = next(iter(info["query"]["pages"].values()))
            meta = (page.get("imageinfo") or [{}])[0].get("extmetadata", {})
            first_image["licence"] = meta.get("LicenseShortName", {}).get("value")
        return dict(he_name=e["he_name"], name=e["name"], candidates=cands)

    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        result = []
        for n, r in enumerate(pool.map(one, entries)):
            result.append(r)
            if n % 100 == 0:
                print(n, r["name"], flush=True)
    json.dump(result, open(OUT / "all-candidates.json", "w"), ensure_ascii=False, indent=0)


main()
