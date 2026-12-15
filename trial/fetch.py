"""Throwaway picture trial: Wikidata candidates and their Commons pictures."""
import json, pathlib, sys, time, urllib.parse, urllib.request

UA = "DerechAgavPictures/0.1 (https://github.com/stuartizon/derech-agav)"
OUT = pathlib.Path("trial/out")


def get(host, params):
    url = f"https://{host}/w/api.php?" + urllib.parse.urlencode({**params, "format": "json"})
    for attempt in range(6):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=30) as r:
                time.sleep(0.5)
                return json.load(r)
        except urllib.error.HTTPError as e:
            print("retry", host, e.code, file=sys.stderr)
            time.sleep(10 + attempt * 10)
    raise SystemExit("gave up")


def value(e, p):
    c = e.get("claims", {}).get(p)
    if not c:
        return None
    v = c[0]["mainsnak"].get("datavalue", {}).get("value")
    return v.get("time", v.get("id")) if isinstance(v, dict) else v


def main():
    names = json.load(open("trial/names.json"))
    (OUT / "thumbs").mkdir(parents=True, exist_ok=True)
    result = {}
    for en, he in names:
        ids = []
        for q, lang in ((en, "en"), (he, "he")):
            ids += [r["id"] for r in get("www.wikidata.org", dict(action="wbsearchentities", search=q, language=lang, uselang="en", limit=5))["search"]]
        ids = list(dict.fromkeys(ids))
        ents = get("www.wikidata.org", dict(action="wbgetentities", ids="|".join(ids), props="labels|descriptions|claims|sitelinks", languages="en|he"))["entities"] if ids else {}
        cands = []
        for i in ids:
            e = ents[i]
            image = value(e, "P18")
            c = dict(id=i, label=e.get("labels", {}).get("en", {}).get("value"), label_he=e.get("labels", {}).get("he", {}).get("value"),
                     desc=e.get("descriptions", {}).get("en", {}).get("value"), born=value(e, "P569"), died=value(e, "P570"),
                     instance_of=value(e, "P31"), hewiki=e.get("sitelinks", {}).get("hewiki", {}).get("title"), image=image)
            if image:
                info = get("commons.wikimedia.org", dict(action="query", titles="File:" + image, prop="imageinfo", iiprop="url|extmetadata|size", iiurlwidth=512))
                ii = next(iter(info["query"]["pages"].values()))["imageinfo"][0]
                meta = {k: v.get("value") for k, v in ii.get("extmetadata", {}).items() if k in ("LicenseShortName", "License", "LicenseUrl", "Artist", "Credit", "Attribution", "AttributionRequired", "Copyrighted", "DateTimeOriginal", "ImageDescription")}
                c.update(width=ii.get("width"), height=ii.get("height"), page=ii.get("descriptionurl"), meta=meta)
                thumb = OUT / "thumbs" / f"{i}.jpg"
                with urllib.request.urlopen(urllib.request.Request(ii["thumburl"], headers={"User-Agent": UA}), timeout=60) as r:
                    thumb.write_bytes(r.read())
                time.sleep(0.5)
            cands.append(c)
        result[en] = cands
        print(en, [(c["id"], c["label"], c["desc"], bool(c["image"])) for c in cands])
    json.dump(result, open(OUT / "candidates.json", "w"), ensure_ascii=False, indent=1)


main()
