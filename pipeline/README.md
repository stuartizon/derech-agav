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
<<<<<<< HEAD
- `streets.json`: one row for each street, with its permanent ID (see [Street IDs](#street-ids)) and the guide entry that tells its story (see [Matching it to the streets](#matching-it-to-the-streets)), each with how it was matched. Building the street shapes adds rows for new streets, for a person to check (see [Checking new streets](#checking-new-streets)).
=======
- `streets.json`: one row for each street, with its permanent ID (see [Street IDs](#street-ids)) and the guide entry that tells its story (see [Matching it to the streets](#matching-it-to-the-streets)), each with how it was matched.
>>>>>>> origin/main

The map and the street shapes aren't committed. CI builds them from the pinned extract and uploads them to Cloudflare R2, and the app pins them (see [The map](#the-map)).

## How the steps fit together

Steps are grey, and each is a `./go` command, apart from uploading to R2. Arrows join steps to the files they read and write. Files are blue when they're committed to the repo, pink when they're on Cloudflare R2, and dashed when they're made during a run and not kept.

### Building the map and the street shapes

This runs in CI when the map or street shapes code, `processed/streets.json` or the pin change. It builds from the pinned extract, so the same commit always gives the same map and street shapes, and both come from the same OpenStreetMap data. `build-street-shapes` gives each street the ID in its row of `processed/streets.json`. A street with no row gets one, with its ID from the register and its story from the guide, and the build fails until a person checks it. Since the extract is pinned, that only happens after a refresh, or a change to which streets the build takes.

```mermaid
flowchart TD
    buildMap["build-map"]
    buildShapes["build-street-shapes"]
    publish["Upload to R2"]

    r2osm("raw/osm/&lt;sha256&gt;.osm.pbf")
<<<<<<< HEAD
    register("raw/street-register.json")
    guide("raw/street-guide.json")
=======
>>>>>>> origin/main
    streets("processed/streets.json")
    tiles("out/tel-aviv.pmtiles")
    shapes("out/streets.geojson")
    r2app("app/map/&lt;sha256&gt;.pmtiles<br>app/streets/&lt;sha256&gt;.geojson")

    r2osm --> buildMap & buildShapes
<<<<<<< HEAD
    register & guide --> buildShapes
    buildShapes <--> streets
=======
    streets --> buildShapes
>>>>>>> origin/main
    buildMap --> tiles
    buildShapes --> shapes
    tiles & shapes --> publish --> r2app

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    classDef temp fill:#F7EEDC,stroke:#1E2A3A,stroke-dasharray:4 3,color:#1E2A3A
    class buildMap,buildShapes,publish step
    class r2osm,r2app r2
<<<<<<< HEAD
    class register,guide,streets repo
=======
    class streets repo
>>>>>>> origin/main
    class tiles,shapes temp
```

### Refreshing the OpenStreetMap data

This runs in CI on the first of each month, or by hand. It's the only way new OpenStreetMap data comes in. It builds the map and street shapes from the new extract to check them, and opens a pull request that changes the pin, with the rows for any new streets, and says whether the checks passed. Merging that pull request runs the build above.

```mermaid
flowchart TD
    osm[("OpenStreetMap,<br>from Geofabrik")]

    keep["Upload to R2"]
    check["build-map and<br>build-street-shapes,<br>to check them"]

    r2osm("raw/osm/&lt;sha256&gt;.osm.pbf")
    streets("processed/streets.json,<br>with rows for new streets")

    osm --> keep --> r2osm --> check --> streets

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    classDef temp fill:#F7EEDC,stroke:#1E2A3A,stroke-dasharray:4 3,color:#1E2A3A
    class keep,check step
    class r2osm r2
    class streets repo
```

### The street register and the street guide

These are fetched by hand and committed, since data.gov.il turns away some cloud machines, and the guide's translation costs money and is reviewed. The street shapes build reads them.

```mermaid
flowchart TD
    datagov[("Street register<br>on data.gov.il")]
    wikisource[("Street guide<br>on Wikisource")]

    fetchRegister["fetch-street-register"]
    fetchGuide["fetch-street-guide"]
    translate["translate-street-guide"]

    register("raw/street-register.json")
<<<<<<< HEAD
    guide("raw/street-guide.json")
    english("processed/street-guide.en.json")

    datagov --> fetchRegister --> register
    wikisource --> fetchGuide --> guide --> translate --> english
=======
    streets("processed/streets.json")
    guide("raw/street-guide.json")
    english("processed/street-guide.en.json")

    datagov --> fetchRegister --> register --> assignIds --> streets
    shapes --> assignIds
    wikisource --> fetchGuide --> guide --> translate --> english
    guide & appShapes --> match --> streets
>>>>>>> origin/main

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    classDef temp fill:#F7EEDC,stroke:#1E2A3A,stroke-dasharray:4 3,color:#1E2A3A
<<<<<<< HEAD
    class fetchRegister,fetchGuide,translate step
    class register,guide,english repo
```

The app bundles the map, the street shapes, `processed/streets.json` and the translation when it's built. It doesn't read the street guide or the register.
=======
    class fetchRegister,assignIds,fetchGuide,translate,match step
    class appShapes r2
    class register,streets,guide,english repo
    class shapes temp
```

The app bundles the map, the street shapes, `processed/streets.json` and the translation when it's built. It doesn't read the street guide or the register. The IDs in `processed/streets.json` go into the street shapes too, which carry each street's ID.
>>>>>>> origin/main

## What runs in CI and what's run by hand

| Step | Runs | Why |
| --- | --- | --- |
| `check` | In CI on every pull request | Lints and tests the code on a small hand-made map, so it needs nothing from outside |
| **Refresh OpenStreetMap data** | In CI, on the first of each month, or when started by hand from the Actions tab | OpenStreetMap changes every day, so new data comes in on purpose, in a pull request you can review, rather than with whatever else merges |
| `download-osm`, `build-map`, `build-street-shapes` | In CI's **publish-map** job, after a merge to `main` that changes their code, the pinned extract or `processed/streets.json`, or when started by hand from the Actions tab | The extract is too large to commit, so CI builds from the pinned one and uploads the results to R2. The app only takes new ones when someone pins them in a pull request |
| `fetch-street-guide` | By hand | The guide is a 2005 book that rarely changes, and its parsed text is reviewed in a pull request |
| `fetch-street-register` | By hand, on your own computer | data.gov.il turns away some cloud machines. The register changes only when streets are named |
| `translate-street-guide` | By hand | Each run costs money, and the translation is reviewed in a pull request |

They're all in one Python project because they share code, and the street shapes build uses the register and the guide.

### Checking new streets

A street with no row in `processed/streets.json`, because it's new in OpenStreetMap or was renamed there, gets one when the street shapes are built. Where its name is the same as a name in the register, or as an entry in the guide, that part says `"same name"`. Otherwise it says `"similar name"`, `"own"` for an ID of our own, or `"none"` for no story found. Each row also has `checked`, which is `true` only when both parts are `"same name"`, and `false` for a person to check. The street shapes checks fail while any street's row has `"checked": false`, and so does `./go check`, so nothing unchecked is published.

<<<<<<< HEAD
The refresh workflow's pull request brings in the new rows, and says how many need checking. On its branch, for each row with `"checked": false`, fix the `id` and `register_name` (see [Street IDs](#street-ids)) or the `guide_entry` (see [Matching it to the streets](#matching-it-to-the-streets)) if they're wrong, setting that part's `_matched_by` to `"by hand"`, and set `checked` to `true`. Pushing that runs CI on the pull request. If the street is new in the register too, run `./go fetch-street-register` on your own computer first.
=======
- **Refreshing OpenStreetMap.** The refresh workflow builds the map and street shapes from the new extract and says in its pull request whether their checks passed. A pull request opened by a workflow doesn't start CI, so this is its only check. If a new or renamed street has no row in `processed/streets.json`, the street shapes checks fail: check out the pull request's branch, run `./go download-osm`, `./go build-street-shapes` and `./go assign-street-ids`, check the new rows, and commit them there. Merging it runs **publish-map**. Then, in the pull request that pins the new map and street shapes in the app, run `./go match-streets` too, since new or renamed streets have no story until you do. Nothing checks this yet.
- **A new copy of the guide** needs `./go translate-street-guide` and `./go match-streets` run again. The translation only redoes the entries that changed.
>>>>>>> origin/main

Rows are never changed or removed once they're there, so a street keeps its ID and story when the guide or the register changes. A new copy of the guide needs `./go translate-street-guide` run again, which only redoes the entries that changed, and the committed checks fail if a row's entry is no longer in the guide.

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

The **Refresh OpenStreetMap data** workflow brings in new data. It runs on the first of each month, or by hand from the Actions tab. It downloads today's extract from Geofabrik (`./go download-latest-osm`), uploads it to R2, builds the map and street shapes from it to check them, and opens a pull request that changes the pin, saying whether the checks passed. If the extract hasn't changed, it does nothing. See [Checking new streets](#checking-new-streets) for what to do with the pull request.

## The street shapes

`build-street-shapes` builds `streets.geojson`, the street shapes the app matches your location against to work out which street you're on ([ADR 0005](../docs/adr/0005-detect-the-current-street-on-the-phone.md)), from the same extract as the map. The map's tiles are too simplified for that ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md)).

```sh
./go download-osm        # if you haven't already
./go build-street-shapes # writes pipeline/out/streets.geojson, adds rows for new streets, and checks them
```

Each feature is one street: all the OpenStreetMap ways with the same Hebrew `name`, joined into a `MultiLineString`, with its permanent `id` (see [Street IDs](#street-ids)), `name`, `name_en` (the commonest `name:en` of its ways, or `null`) and `osm_way_ids` properties. It has only walkable highways, so no motorways or trunk roads, and no service roads with names that describe them, like the Central Bus Station's ramps ("Floor 2") and car park entrances, and only streets inside Tel Aviv-Yafo's municipal boundary from OpenStreetMap; a way that crosses the city line is kept whole. The code is in `src/derech_agav_pipeline/street_shapes/`, and the tests in `street_shapes_checks/` check the real file: that well-known streets are there with English names, that the neighbouring towns aren't, that every street's row is checked, and that it fits a 5 MB budget.

The publish-map job uploads `streets.geojson` to R2 with the map. The app pins it in `app/street-shapes.properties`, the same way as the map, and bundles it.

The file isn't committed. The **publish-map** job builds and checks it too, and uploads it with the map. Neighbourhoods come later.

## Street IDs

The app saves the streets you've walked by ID, so each street has an ID that never changes ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md), [ADR 0027](../docs/adr/0027-street-ids-from-the-national-street-register.md)). OpenStreetMap has no ID for a street, only for its ways, which are split and merged all the time. So a street's ID is its code in the national street register, which the Population and Immigration Authority publishes [on data.gov.il](https://data.gov.il/he/datasets/population_authority/israel-streets-synom), with other names for each street, such as old spellings, and the number a street had before it was named.

`fetch-street-register` saves Tel Aviv-Yafo's rows of the register to `raw/street-register.json`, sorted by code. Each row is a `code`, the street's `official_code`, and a `name`: the row whose code is the official code has the official name, and the others are other names for it. The register changes when streets are named, so run this by hand now and then, and commit the result. data.gov.il turns away some cloud machines, so run it on your own computer:

```sh
./go fetch-street-register  # rewrites pipeline/raw/street-register.json
```

<<<<<<< HEAD
`build-street-shapes` gives every street that has no row in `processed/streets.json` an ID, in a new row, keeping the rows already there. Each row is a `street` (the Hebrew name in OpenStreetMap), its `id`, the official name for its code in `register_name`, or `null`, and how it was matched in `id_matched_by`, followed by its story (see [Matching it to the streets](#matching-it-to-the-streets)). The ID is matched like this:
=======
`assign-street-ids` gives every street in `out/streets.geojson` that has no ID yet one, with a new row in `processed/streets.json`, keeping the rows already there. It's run by hand after `./go build-street-shapes` says a street has no ID:

```sh
./go assign-street-ids  # updates pipeline/processed/streets.json, and lists the new rows to check
```

Each row in `processed/streets.json` is a `street` (the Hebrew name in OpenStreetMap), its `id`, the official name for its code in `register_name`, or `null`, and how the ID was matched in `id_matched_by`, followed by its story (see [Matching it to the streets](#matching-it-to-the-streets)). A new row has no story until `./go match-streets` runs. The ID is matched like this:
>>>>>>> origin/main

1. `"same name"`: the street's name is an official or other name in the register.
2. `"similar name"`: the names are the same once Hebrew points, punctuation, word order, titles like "הרב", and ו and י are set aside, and then street types like "סמטת" too, as long as only one code fits.
3. `"own"`: anything else, like bridges, most squares and newly named streets, gets an ID of our own, from 100000 up, so it can't clash with a code.

<<<<<<< HEAD
A new row is checked automatically only when its ID and its story both matched by `"same name"` (see [Checking new streets](#checking-new-streets)). A row fixed by hand says `"by hand"`.

Streets that share a code share the ID only if they touch, or nearly (within 100 m, since pieces of one street in OpenStreetMap often stop short of each other), so that they're really one street in pieces, like ז'בוטינסקי and שביל ז'בוטינסקי. Separate places with one name get their own IDs, since walking one shouldn't color in the other: the place with a street whose name is in the register keeps the code. To fix a row, change its `id` or `register_name` and set `id_matched_by` to `"by hand"`. Rows are never changed or removed once published, even if the street leaves OpenStreetMap, so an ID never changes meaning. A renamed street gets a new row, which usually finds the same code through the register's other names.
=======
Streets that share a code share the ID only if they touch, or nearly (within 100 m, since pieces of one street in OpenStreetMap often stop short of each other), so that they're really one street in pieces, like ז'בוטינסקי and שביל ז'בוטינסקי. Separate places with one name get their own IDs, since walking one shouldn't color in the other: the place with a street whose name is in the register keeps the code. Check the `"similar name"` and `"own"` rows by hand before they're published. To fix one, change its `id` or `register_name` and set `id_matched_by` to `"checked"`. Rows are never changed or removed once published, even if the street leaves OpenStreetMap, so an ID never changes meaning. A renamed street gets a new row, which usually finds the same code through the register's other names.
>>>>>>> origin/main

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

<<<<<<< HEAD
When `build-street-shapes` adds a row for a new street, it also links the street to its entry in the guide, by comparing their Hebrew names, in the row's `guide_entry` and `guide_entry_matched_by`. The two sources write names differently: "שדרות רוטשילד" in OpenStreetMap is "רוטשילד, בנימין אדמונד דה, הברון" in the guide. So names are compared as sets of words, without Hebrew points, punctuation, street types like "שדרות" or "סמטת", or titles like "הרב" or "ד\"ר". A street matches an entry when:
=======
`match-streets` links each street in the street shapes to its entry in the guide, by comparing their Hebrew names, in the `guide_entry` and `guide_entry_matched_by` of its row in `processed/streets.json`. Every street needs a row already, from `./go assign-street-ids`. It matches the street shapes the app pins in `app/street-shapes.properties`, which `./go` downloads first, so the matches are for the streets the app knows. Run it by hand after a new guide or new street shapes, and commit the result:

```sh
./go match-streets  # updates pipeline/processed/streets.json, and lists what's left over
```

The two sources write names differently: "שדרות רוטשילד" in OpenStreetMap is "רוטשילד, בנימין אדמונד דה, הברון" in the guide. So names are compared as sets of words, without Hebrew points, punctuation, street types like "שדרות" or "סמטת", or titles like "הרב" or "ד\"ר". A street matches an entry when:
>>>>>>> origin/main

1. their words are the same (`"same name"`), or else
2. only one entry is similar (`"similar name"`): spelled the same once ו and י are left out, or with the street's words among the entry's, as in "ריינס" and "ריינס, יצחק יעקב". The guide's other names for an entry count here too.

A pointer leads to the entry it points to. An entry whose name another entry shares, like the two called "יעקב", is never matched automatically, since the name can't say which is meant.

<<<<<<< HEAD
A street with no entry says `"none"`. A new row with anything but `"same name"` is left with `"checked": false` for a person, or Claude, to check (see [Checking new streets](#checking-new-streets)). To fix one, set its `guide_entry` to the entry's Hebrew `name` exactly as `street-guide.json` has it, or `null` when the street has no entry, and set `guide_entry_matched_by` to `"by hand"`.
=======
Anything else is left with `"guide_entry_matched_by": "none"` for a person, or Claude, to check by hand. Set its `guide_entry` to the entry's Hebrew `name` exactly as `street-guide.json` has it, or leave it `null` when the street has no entry, and set `guide_entry_matched_by` to `"checked"`. A later run keeps checked rows as they are, so hand fixes stick, and works out every other row again. To overrule a wrong automatic match, check it in the same way.
>>>>>>> origin/main

Most streets with no entry are numbered streets, bridges, parks and squares, or were named after the guide was printed in 2005. Most entries with no street are for streets that have since been renamed or aren't walkable, and photo captions the parser took for entries.
