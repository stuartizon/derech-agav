# Pipeline

The offline content pipeline, in Python ([ADR 0013](../docs/adr/0013-build-the-content-pipeline-in-python.md)). It runs in CI ([ADR 0019](../docs/adr/0019-build-and-publish-content-in-ci.md)), and can be run locally while developing.

## Data sources

The pipeline works from three outside sources:

| Source | What it gives us | How it gets here | Kept in |
| --- | --- | --- | --- |
| [OpenStreetMap](https://www.openstreetmap.org), from the [Geofabrik extract for Israel](https://download.geofabrik.de/asia/israel-and-palestine.html) | The offline map, and the street shapes the app works out your street from | The **Refresh OpenStreetMap data** workflow, monthly or by hand | Cloudflare R2, as it's too large to commit. `raw/osm.properties` pins the extract every build uses |
| The Tel Aviv-Yafo Municipality's [street guide](https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו), on Hebrew Wikisource | The text the stories start from, one entry per street namesake | `./go fetch-street-guide`, by hand | `raw/street-guide.json`, parsed |
| The national [street register](https://data.gov.il/he/datasets/population_authority/israel-streets-synom), on data.gov.il | Official street codes, which become the permanent street IDs | `./go fetch-street-register`, by hand on your own computer, since data.gov.il turns away some cloud machines | `raw/street-register.json` |

`raw/` holds only copies of outside data, written by the fetch commands and the refresh workflow, or a pin to one. Don't edit them by hand; fetch them again.

`processed/` holds what our code makes from the sources, with fixes made by hand that later runs keep:

- `street-guide.en.json`: the guide's English translation (see [Translating it](#translating-it)).
- `street-matches.json`: the guide entry for each street (see [Matching it to the streets](#matching-it-to-the-streets)).
- `street-ids.json`: the permanent ID of each street (see [Street IDs](#street-ids)).

The map and the street shapes aren't committed. CI builds them from the pinned extract and uploads them to Cloudflare R2, and the app pins them (see [The map](#the-map)).

## How the steps fit together

Each step is a `./go` command, apart from uploading to R2 and opening the pull request. Arrows join steps to the files they read and write. In the diagrams:

- **Steps** are blue when they run in CI, and yellow when they're run by hand.
- **Files** are pink when they're on Cloudflare R2, white when they're committed to the repo, and dashed when they're made during a run and not kept.

### Building the map and the street shapes

This runs in CI when the map or street shapes code, the street IDs or the pin change. It builds from the pinned extract, so the same commit always gives the same map and street shapes, and both come from the same OpenStreetMap data.

```mermaid
flowchart TD
    downloadOsm["download-osm"]
    buildMap["build-map"]
    buildShapes["build-street-shapes"]
    publish["Upload to R2"]

    r2osm("raw/osm/&lt;sha256&gt;.osm.pbf")
    pin("raw/osm.properties")
    ids("processed/street-ids.json")
    extract("israel.osm.pbf")
    tiles("out/tel-aviv.pmtiles")
    shapes("out/streets.geojson")
    r2app("app/map/&lt;sha256&gt;.pmtiles<br>app/streets/&lt;sha256&gt;.geojson")
    app[["The app"]]

    r2osm & pin --> downloadOsm --> extract --> buildMap & buildShapes
    ids --> buildShapes
    buildMap --> tiles
    buildShapes --> shapes
    tiles & shapes --> publish --> r2app
    r2app -- "pinned by hand" --> app

    classDef ci fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#FFFFFF,stroke:#1E2A3A,color:#1E2A3A
    classDef temp fill:#F7EEDC,stroke:#1E2A3A,stroke-dasharray:4 3,color:#1E2A3A
    class downloadOsm,buildMap,buildShapes,publish ci
    class r2osm,r2app r2
    class pin,ids repo
    class extract,tiles,shapes temp
```

### Refreshing the OpenStreetMap data

This runs in CI on the first of each month, or by hand. It's the only way new OpenStreetMap data comes in. It builds the map and street shapes from the new extract only to check them, and says in its pull request whether they passed. Merging that pull request changes the pin, which runs the build above.

```mermaid
flowchart TD
    osm[("OpenStreetMap,<br>from Geofabrik")]

    downloadLatest["download-latest-osm"]
    keep["Upload to R2"]
    check["build-map and<br>build-street-shapes,<br>to check them"]
    pr["Open a pull request"]

    extract("israel.osm.pbf")
    r2osm("raw/osm/&lt;sha256&gt;.osm.pbf")
    pin("raw/osm.properties")

    osm --> downloadLatest --> extract --> keep --> r2osm
    extract --> check --> pr
    keep --> pr -- "changes" --> pin

    classDef ci fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#FFFFFF,stroke:#1E2A3A,color:#1E2A3A
    classDef temp fill:#F7EEDC,stroke:#1E2A3A,stroke-dasharray:4 3,color:#1E2A3A
    class downloadLatest,keep,check,pr ci
    class r2osm r2
    class pin repo
    class extract temp
```

### Street IDs and stories

These are run by hand and committed. Street IDs and matches read the street shapes, so they need catching up after a refresh (see [Keeping them in step](#keeping-them-in-step)).

```mermaid
flowchart TD
    datagov[("Street register<br>on data.gov.il")]
    wikisource[("Street guide<br>on Wikisource")]

    fetchRegister["fetch-street-register"]
    assignIds["assign-street-ids"]
    fetchGuide["fetch-street-guide"]
    translate["translate-street-guide"]
    match["match-streets"]

    shapes("out/streets.geojson,<br>built from the pinned extract")
    appShapes("app/streets/&lt;sha256&gt;.geojson,<br>the street shapes the app pins")
    register("raw/street-register.json")
    ids("processed/street-ids.json")
    guide("raw/street-guide.json")
    english("processed/street-guide.en.json")
    matches("processed/street-matches.json")
    app[["The app"]]

    datagov --> fetchRegister --> register --> assignIds --> ids
    shapes --> assignIds
    wikisource --> fetchGuide --> guide --> translate --> english
    guide & appShapes --> match --> matches
    english & matches --> app

    classDef hand fill:#F5C242,stroke:#B8860B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#FFFFFF,stroke:#1E2A3A,color:#1E2A3A
    classDef temp fill:#F7EEDC,stroke:#1E2A3A,stroke-dasharray:4 3,color:#1E2A3A
    class fetchRegister,assignIds,fetchGuide,translate,match hand
    class appShapes r2
    class register,ids,guide,english,matches repo
    class shapes temp
```

The app bundles the map, the street shapes, the matches and the translation when it's built. It doesn't read the street guide or the register. `processed/street-ids.json` goes into the street shapes, which carry each street's ID.

## What runs in CI and what's run by hand

| Step | Runs | Why |
| --- | --- | --- |
| `check` | In CI on every pull request | Lints and tests the code on a small hand-made map, so it needs nothing from outside |
| **Refresh OpenStreetMap data** | In CI, on the first of each month, or when started by hand from the Actions tab | OpenStreetMap changes every day, so new data comes in on purpose, in a pull request you can review, rather than with whatever else merges |
| `download-osm`, `build-map`, `build-street-shapes` | In CI's **publish-map** job, after a merge to `main` that changes their code, the pinned extract or `processed/street-ids.json`, or when started by hand from the Actions tab | The extract is too large to commit, so CI builds from the pinned one and uploads the results to R2. The app only takes new ones when someone pins them in a pull request |
| `fetch-street-guide` | By hand | The guide is a 2005 book that rarely changes, and its parsed text is reviewed in a pull request |
| `fetch-street-register` | By hand, on your own computer | data.gov.il turns away some cloud machines. The register changes only when streets are named |
| `translate-street-guide` | By hand | Each run costs money, and the translation is reviewed in a pull request |
| `assign-street-ids` | By hand | IDs are permanent, so a person checks the new ones before they're published |
| `match-streets` | By hand | A person checks the streets it couldn't match, and those fixes are kept |

They're all in one Python project because they share code, and the street IDs and the matches both depend on the street shapes.

### Keeping them in step

The street IDs and the matches are made from the street shapes, so they only need catching up when the street shapes change: when new OpenStreetMap data is pinned.

- **Refreshing OpenStreetMap.** The refresh workflow builds the map and street shapes from the new extract and says in its pull request whether their checks passed. A pull request opened by a workflow doesn't start CI, so this is its only check. If a new or renamed street has no row in `processed/street-ids.json`, the street shapes checks fail: check out the pull request's branch, run `./go download-osm`, `./go build-street-shapes` and `./go assign-street-ids`, check the new rows, and commit them there. Merging it runs **publish-map**. Then, in the pull request that pins the new map and street shapes in the app, run `./go match-streets` too, since new or renamed streets have no story until you do. Nothing checks this yet.
- **A new copy of the guide** needs `./go translate-street-guide` and `./go match-streets` run again. The translation only redoes the entries that changed.

A change to the pipeline's code never needs either, since it builds from the same extract.

## Running it

It runs in Docker, so the only thing to install is [Docker](https://docs.docker.com/get-docker/). `Dockerfile` pins the Python environment: Python, [uv](https://docs.astral.sh/uv/) and the locked dependencies. Planetiler runs in its own container, from its official image pinned in `docker-compose.yml` at the root of the repo. Both mount the repo, and `./go` at the root of the repo wraps the commands. CI runs the same commands. From the root of the repo:

```sh
./go check               # lint, check formatting, type check and test, as CI does
./go format              # format the code
./go test -k sea         # run some tests; arguments go to pytest
```

`./go test` first builds a small test map from the hand-made extract in `tests/osm_fixture.py`, through the same four steps, and the tests check it. Running pytest on its own needs that map, so use `./go test`. Each command rebuilds the Python image first if its Dockerfile or dependencies changed.

For anything else, `docker compose run --rm pipeline <command>` runs it in the image. They run in `pipeline/`, so paths are relative to it.

## The map

`build-map` builds the offline Tel Aviv map, `tel-aviv.pmtiles`, from an OpenStreetMap extract with [Planetiler](https://github.com/onthegomap/planetiler) ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)):

```sh
./go download-osm        # the pinned OpenStreetMap extract for Israel, to pipeline/israel.osm.pbf
./go build-map           # writes pipeline/out/tel-aviv.pmtiles and checks it
```

`./go build-map` runs four steps, each in its own container: `build-sea` (Python) builds the sea from the coastline, `build-city-edge` (Python) builds the land outside Tel Aviv-Yafo and the city limit from its municipal boundary, so the style can set the city apart from its neighbours, Planetiler builds the tiles with the schema in `src/derech_agav_pipeline/map/planetiler.yml`, which also sets the map's bounds and zooms, and `check-map` (Python) checks the result. They share files through the mounted repo. Then the tests in `map_checks/` check the real map: that real streets have English names, the sea and beaches are where they should be, Ramat Gan is outside the city, and it fits the 20 MB size budget. To upgrade Planetiler, change its image version and digest in `docker-compose.yml`.

The map isn't committed to the repo ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)). The **publish-map** job of the Pipeline workflow builds it from the pinned extract, checks it and uploads it to Cloudflare R2 ([ADR 0028](../docs/adr/0028-keep-map-files-on-r2-by-content-hash.md)). Each file is stored under its own SHA-256, such as `app/map/<sha256>.pmtiles`, under `app/` with everything else the app downloads, so a URL always gives the same bytes. It runs when a change to the map build or the pinned extract merges to `main`, or when you run the Pipeline workflow by hand from the Actions tab, on any branch. The app pins one map in `app/map.properties`; to ship a new map, copy the two lines from the run's summary into that file in a pull request, and say in the description what changed and the new size. Gradle downloads the pinned file when it builds the app and fails if its SHA-256 doesn't match.

### The OpenStreetMap extract

Every build uses the extract that `raw/osm.properties` pins, by URL and SHA-256 ([ADR 0029](../docs/adr/0029-build-the-map-from-a-pinned-openstreetmap-extract.md)), so a build of the same commit always gives the same map and street shapes, wherever it runs. `./go download-osm` downloads it and checks it. Geofabrik only keeps today's extract, so the pinned ones are kept on R2, as `raw/osm/<sha256>.osm.pbf`.

The **Refresh OpenStreetMap data** workflow brings in new data. It runs on the first of each month, or by hand from the Actions tab. It downloads today's extract from Geofabrik (`./go download-latest-osm`), uploads it to R2, builds the map and street shapes from it to check them, and opens a pull request that changes the pin, saying whether the checks passed. If the extract hasn't changed, it does nothing. See [Keeping them in step](#keeping-them-in-step) for what to do with the pull request.

## The street shapes

`build-street-shapes` builds `streets.geojson`, the street shapes the app matches your location against to work out which street you're on ([ADR 0005](../docs/adr/0005-detect-the-current-street-on-the-phone.md)), from the same extract as the map. The map's tiles are too simplified for that ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md)).

```sh
./go download-osm        # if you haven't already
./go build-street-shapes # writes pipeline/out/streets.geojson and checks it
```

Each feature is one street: all the OpenStreetMap ways with the same Hebrew `name`, joined into a `MultiLineString`, with its permanent `id` (see [Street IDs](#street-ids)), `name`, `name_en` (the commonest `name:en` of its ways, or `null`) and `osm_way_ids` properties. It has only walkable highways, so no motorways or trunk roads, and no service roads with names that describe them, like the Central Bus Station's ramps ("Floor 2") and car park entrances, and only streets inside Tel Aviv-Yafo's municipal boundary from OpenStreetMap; a way that crosses the city line is kept whole. The code is in `src/derech_agav_pipeline/street_shapes/`, and the tests in `street_shapes_checks/` check the real file: that well-known streets are there with English names, that the neighbouring towns aren't, that every street has an ID, and that it fits a 5 MB budget.

The publish-map job uploads `streets.geojson` to R2 with the map. The app pins it in `app/street-shapes.properties`, the same way as the map, and bundles it.

The file isn't committed. The **publish-map** job builds and checks it too, and uploads it with the map. Neighbourhoods come later.

## Street IDs

The app saves the streets you've walked by ID, so each street has an ID that never changes ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md), [ADR 0027](../docs/adr/0027-street-ids-from-the-national-street-register.md)). OpenStreetMap has no ID for a street, only for its ways, which are split and merged all the time. So a street's ID is its code in the national street register, which the Population and Immigration Authority publishes [on data.gov.il](https://data.gov.il/he/datasets/population_authority/israel-streets-synom), with other names for each street, such as old spellings, and the number a street had before it was named.

`fetch-street-register` saves Tel Aviv-Yafo's rows of the register to `raw/street-register.json`, sorted by code. Each row is a `code`, the street's `official_code`, and a `name`: the row whose code is the official code has the official name, and the others are other names for it. The register changes when streets are named, so run this by hand now and then, and commit the result. data.gov.il turns away some cloud machines, so run it on your own computer:

```sh
./go fetch-street-register  # rewrites pipeline/raw/street-register.json
```

`assign-street-ids` gives every street in `out/streets.geojson` that has no ID yet one, in the committed ID register `processed/street-ids.json`, keeping the rows already there. It's run by hand after `./go build-street-shapes` says a street has no ID:

```sh
./go assign-street-ids  # updates pipeline/processed/street-ids.json, and lists the new rows to check
```

Each row is a `street` (the Hebrew name in OpenStreetMap), its `id`, the official name for its code in `register`, or `null`, and how it was matched in `match`:

1. `"same name"`: the street's name is an official or other name in the register.
2. `"similar name"`: the names are the same once Hebrew points, punctuation, word order, titles like "הרב", and ו and י are set aside, and then street types like "סמטת" too, as long as only one code fits.
3. `"own"`: anything else, like bridges, most squares and newly named streets, gets an ID of our own, from 100000 up, so it can't clash with a code.

Streets that share a code share the ID only if they touch, or nearly (within 100 m, since pieces of one street in OpenStreetMap often stop short of each other), so that they're really one street in pieces, like ז'בוטינסקי and שביל ז'בוטינסקי. Separate places with one name get their own IDs, since walking one shouldn't color in the other: the place with a street whose name is in the register keeps the code. Check the `"similar name"` and `"own"` rows by hand before they're published. To fix one, change its `id` or `register` and set `match` to `"checked"`. Rows are never changed or removed once published, even if the street leaves OpenStreetMap, so an ID never changes meaning. A renamed street gets a new row, which usually finds the same code through the register's other names.

## The street guide

`fetch-street-guide` fetches the Tel Aviv-Yafo Municipality's street guide (*מדריך הרחובות*) from its Hebrew [Wikisource copy](https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו) and parses it into `raw/street-guide.json`, the text the stories start from ([ADR 0018](../docs/adr/0018-content-sources-and-credits.md)). The guide is a 2005 book that rarely changes, so the parsed file is committed: later steps and reviews work from it, and CI doesn't need Wikisource. Run this by hand when you change the parser, or to take in Wikisource's edits, and commit the result:

```sh
./go fetch-street-guide  # rewrites pipeline/raw/street-guide.json and checks it
```

The guide has one Wikisource page per letter, and `src/derech_agav_pipeline/street_guide/fetch.py` asks the MediaWiki API for the latest revision of each in one request. Every entry records the `revision` it came from, so if a rebuild picks up an edit on Wikisource, the diff of `street-guide.json` shows it.

Each entry is one heading in the guide, with:

- `name`: who or what the entry is about, as the guide writes it, usually "surname, first name". The guide isn't consistent: the א page puts first names first, and ב and ג leave out the comma.
- `other_names`: anything in brackets, such as a birth name, and `street_type`: the kind of street when the heading says, such as סמטה or שדרות.
- `born` and `died`: the years in the heading, or `null`. A heading that gives a century instead, as in "המאה ה־17", has neither, and the century is left out of the name.
- `see`: for a heading that only points to another entry ("– ראו"), the entry it points to. Pointers have no text. An alley or square with no text of its own, like "שמעון בר יוחאי [סמטה]", points to the street it's named with, and an entry whose only text is "ראו לעיל" (see above) points to the entry before it, and so does an entry whose only text is "ראו X". The PDF copy lost the heading markup of some pointers, leaving them as lines like "בחור אליהו – ראו אליהו בחור" inside the entry before, so those lines are split out as pointers, and any text after one is the entry whose heading was lost. Empty copies of a heading are left out.
- `text`: the entry as plain Hebrew paragraphs, without wiki markup. The printed guide's asterisks, which mark a word with an entry of its own, are left out.
- `letter` and `revision`: the page and revision it came from.

Letters נ to ת were pasted into Wikisource from the PDF without tidying, so the parser strips their hidden direction marks, copes with jumbled brackets and commas, and moves spaces and punctuation back to the right side of numbers, as in "ב־ ,1954לא" for "ב־1954, לא". On every page it puts ranges of years low to high, which the guide writes high to low, and drops the asides Wikisource's editors added that link to Wikipedia. Wikisource's footnotes are left out, but a few photo captions in the guide come through as entries. `./go fetch-street-guide` then runs the tests in `street_guide_checks/` on the new file: about 1,900 entries, each with a name and text, no markup left, tidy punctuation, and some well-known entries. It isn't published to the app. Matching entries to streets comes next (see [Matching it to the streets](#matching-it-to-the-streets)).

### Translating it

`translate-street-guide` translates the guide's entries into English with Claude, into `processed/street-guide.en.json` ([ADR 0023](../docs/adr/0023-translate-the-street-guide-with-claude.md)). Each run costs money, so it's run by hand, not in CI, and the result is committed and reviewed in a pull request. It needs an Anthropic API key in `ANTHROPIC_API_KEY`:

```sh
export ANTHROPIC_API_KEY=...
./go translate-street-guide 'לסל, פרדיננד' 'נורדאו, מקס, ד"ר'  # only these entries, by Hebrew name
./go translate-street-guide                                    # every entry not yet translated
```

Each English entry has the `letter` and Hebrew name (`he_name`) of the entry it translates, its English `name` and `text`, and an `input_hash` of the Hebrew, the prompt and the model. A run skips entries whose hash is already in the file, so after a parser fix or a Wikisource edit it only translates the entries that changed, and it drops translations of entries that are gone. Changing the prompt or the model in `src/derech_agav_pipeline/street_guide/translate.py` changes every hash, so the next run translates everything again. Pointers to other entries have no text and aren't translated.

### Matching it to the streets

`match-streets` links each street in the street shapes to its entry in the guide, by comparing their Hebrew names, into `processed/street-matches.json`. It matches the street shapes the app pins in `app/street-shapes.properties`, which `./go` downloads first, so the matches are for the streets the app knows. Run it by hand after a new guide or new street shapes, and commit the result:

```sh
./go match-streets  # updates pipeline/processed/street-matches.json, and lists what's left over
```

The two sources write names differently: "שדרות רוטשילד" in OpenStreetMap is "רוטשילד, בנימין אדמונד דה, הברון" in the guide. So names are compared as sets of words, without Hebrew points, punctuation, street types like "שדרות" or "סמטת", or titles like "הרב" or "ד\"ר". A street matches an entry when:

1. their words are the same (`"same name"`), or else
2. only one entry is similar (`"similar name"`): spelled the same once ו and י are left out, or with the street's words among the entry's, as in "ריינס" and "ריינס, יצחק יעקב". The guide's other names for an entry count here too.

A pointer leads to the entry it points to. An entry whose name another entry shares, like the two called "יעקב", is never matched automatically, since the name can't say which is meant.

Anything else is left with `"match": "none"` for a person, or Claude, to check by hand. Set its `entry` to the entry's Hebrew `name` exactly as `street-guide.json` has it, or leave it `null` when the street has no entry, and set `match` to `"checked"`. A later run keeps checked rows as they are, so hand fixes stick, and works out every other row again. To overrule a wrong automatic match, check it in the same way.

The run lists the streets still to check, and the guide's entries with no street. Most streets with no entry are numbered streets, bridges, parks and squares, or were named after the guide was printed in 2005. Most entries with no street are for streets that have since been renamed or aren't walkable, and photo captions the parser took for entries.
