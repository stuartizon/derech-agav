# Pipeline

The offline content pipeline, in Python ([ADR 0013](../docs/adr/0013-build-the-content-pipeline-in-python.md)). It runs in CI ([ADR 0019](../docs/adr/0019-build-and-publish-content-in-ci.md)), and can be run locally while developing.

## Data sources

The pipeline works from four outside sources:

| Source | What it gives us | How it gets here | Kept in |
| --- | --- | --- | --- |
| [OpenStreetMap](https://www.openstreetmap.org), from the [Geofabrik extract for Israel](https://download.geofabrik.de/asia/israel-and-palestine.html) | The offline map, and the street shapes the app works out your street from | The **Refresh OpenStreetMap data** workflow, monthly or by hand | Cloudflare R2, as it's too large to commit. `data/raw/osm.properties` pins the extract every build uses |
| The Tel Aviv-Yafo Municipality's [street guide](https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו), on Hebrew Wikisource, and its [PDF of the streets named since 2005](https://www.tel-aviv.gov.il/Visitors/KnowTelAviv/Pages/streets.aspx) | The text the stories start from, one entry per street namesake | `./go fetch-street-guide`, by hand on your own computer, since the municipality's site turns away cloud machines | `data/raw/street-guide.json`, parsed |
| The national [street register](https://data.gov.il/he/datasets/population_authority/israel-streets-synom), on data.gov.il | Official street codes, which become the permanent street IDs | `./go fetch-street-register`, by hand on your own computer, since data.gov.il turns away some cloud machines | `data/raw/street-register.json` |
| [Google Gemini](../docs/gemini-portraits.md) | An image of who or what each story is about, with, for some, a caption | Painted by asking Claude, looked at, and cropped with `./go add-image` | Cloudflare R2, each story's finished image and a smaller file of it, listed in `data/lookup/images.json` |

`data/raw/` holds only copies of outside data, written by the fetch commands and the refresh workflow, or a pin to one. Don't edit them by hand; fetch them again.

`data/lookup/` holds lists we keep by hand, or by asking Claude to edit them:

- `word-pointing.json`: the Hebrew names the stories are recorded with, in pointed Hebrew (see [Pointed names](#pointed-names)).
- `street-index.json`: one row for each street, with its permanent ID (see [Street IDs](#street-ids)), the ID of the guide entry that tells its story (see [Matching it to the streets](#matching-it-to-the-streets)), and its English name (see [English names](#english-names)). The refresh workflow drafts rows for new streets, for a person to check (see [Checking new streets](#checking-new-streets)), but every other change is made by hand.
- `images.json`: each story's image, by the SHA-256s of its original and its smaller file on R2, and what it shows, if that needs explaining (see [The images](#the-images)).
- `sort-names.json`: the names My Tel Aviv sorts the stories by, for the few stories the rules get wrong (see [Sort names](#sort-names)).
- `story-groups.json`: the names, colors and subgroups of the groups My Tel Aviv shows the stories in (see [Story groups](#story-groups)).

`data/processed/` holds what our code makes from the sources, with fixes made by hand that later runs keep:

- `street-guide.en.json`: the guide's English translation (see [Translating it](#translating-it)).
- `recordings.json`: the stories recorded so far, by story ID, each with the SHA-256s on R2 of its original MP3 and of the Opus the app plays (see [Recording the stories](#recording-the-stories)).

The map, the street shapes and the stories file aren't committed. CI builds the map and street shapes from the pinned extract and uploads them to Cloudflare R2, and the manifest points the app to them (see [The map](#the-map)). CI builds the stories file from the translation, the recordings, the images, the street index and the story groups, and publishes it to R2, where the app downloads it (see [The stories file](#the-stories-file)).

## How the steps fit together

Steps are grey, and each is a `./go` command, apart from uploading to R2. Arrows join steps to the files they read and write. Files are blue when they're committed to the repo, and pink when they're on Cloudflare R2. A step that writes to R2 builds the file locally first, and CI uploads it.

### On a merge to main

This runs in CI on a merge to `main`. The map and street shapes are built when the map or street shapes code, `data/lookup/street-index.json` or the pin change. It builds from the pinned extract, so the same commit always gives the same map and street shapes, and both come from the same OpenStreetMap data. `build-street-shapes` only reads `data/lookup/street-index.json`, and gives each street the ID in its row. A street with no row fails the build. `build-map` reads it too, to label each street with its English name. Since the extract is pinned, new streets only come with a refresh, which adds their rows (see below), or a change to which streets the build takes.

Then the manifest is written when the stories, the map or its style change: `build-stories` builds the stories file, and once `build-manifest` has checked that every recording and image it lists is on R2, CI uploads it and the style, and then the manifest that points to them and to the map (see [Publishing the stories and the map](#publishing-the-stories-and-the-map)).

```mermaid
---
config:
  layout: layered
  layered:
    edgeRouting: straight
    lineHops: false
---
flowchart TD
    buildMap["build-map"]
    buildShapes["build-street-shapes"]
    buildStories["build-stories"]
    buildManifest["build-manifest"]

    r2osm("raw/osm/&lt;sha256&gt;.osm.pbf")
    streetIndex("data/lookup/street-index.json")
    neighborhoods("data/lookup/neighborhoods.json")
    english("data/processed/street-guide.en.json")
    recordings("data/processed/recordings.json")
    images("data/lookup/images.json")
    guide("data/raw/street-guide.json")
    sortNames("data/lookup/sort-names.json")
    storyGroups("data/lookup/story-groups.json")
    style("src/.../map/style.json")
    tiles("app/map/&lt;sha256&gt;.pmtiles")
    shapes("app/street-shapes/&lt;sha256&gt;.geojson")
    audio("app/audio/&lt;sha256&gt;.ogg")
    images("app/images/&lt;sha256&gt;.webp")
    stories("app/stories/&lt;sha256&gt;.json")
    manifest("app/manifest/v5.json")

    r2osm --> buildMap & buildShapes
    streetIndex --> buildMap & buildShapes
    neighborhoods --> buildShapes
    buildMap --> tiles
    buildShapes --> shapes
    english & guide & recordings & streetIndex & sortNames & storyGroups & images --> buildStories --> stories
    stories & audio & images & style & tiles & shapes --> buildManifest --> manifest

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1F4E86,color:#1E2A3A
    class buildMap,buildShapes,buildStories,buildManifest step
    class r2osm,tiles,shapes,audio,images,stories,manifest r2
    class streetIndex,neighborhoods,english,guide,sortNames,storyGroups,recordings,images,style repo
```

### Refreshing the OpenStreetMap data

This runs in CI on the first of each month, or by hand. It's the only way new OpenStreetMap data comes in. `build-street-index` adds a row to `data/lookup/street-index.json` for each new street in the new extract, from the register and the guide. Then it builds the map from the new extract to check it, and opens a pull request that changes the pin, with those rows to check, and says whether the map checks passed. Merging that pull request runs the build above.

```mermaid
flowchart TD
    osm[("OpenStreetMap,<br>from Geofabrik")]

    keep["Upload to R2"]
    buildMap["build-map,<br>to check it"]
    buildIndex["build-street-index"]

    r2osm("raw/osm/&lt;sha256&gt;.osm.pbf")
    register("data/raw/street-register.json")
    guide("data/raw/street-guide.json")
    streetIndex("data/lookup/street-index.json,<br>with rows for new streets")

    osm --> keep --> r2osm --> buildIndex & buildMap
    register & guide --> buildIndex
    buildIndex --> streetIndex --> buildMap

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1F4E86,color:#1E2A3A
    class keep,buildMap,buildIndex step
    class r2osm r2
    class register,guide,streetIndex repo
```

### The street register and the street guide

These are fetched by hand and committed, since data.gov.il turns away some cloud machines, and the guide's translation costs money and is reviewed. The refresh workflow reads them, to add rows for new streets.

```mermaid
flowchart TD
    datagov[("Street register<br>on data.gov.il")]
    wikisource[("Street guide on Wikisource,<br>and the streets since 2005")]

    fetchRegister["fetch-street-register"]
    fetchGuide["fetch-street-guide"]
    translate["translate-street-guide"]

    register("data/raw/street-register.json")
    guide("data/raw/street-guide.json")
    english("data/processed/street-guide.en.json")
    index("data/lookup/street-index.json")

    datagov --> fetchRegister --> register
    wikisource --> fetchGuide --> guide --> translate --> english
    index --> translate
    register --> translate

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1F4E86,color:#1E2A3A
    class fetchRegister,fetchGuide,translate step
    class register,guide,english,index repo
```

The translation reads the street index for its English street names, and the register for the streets' official Hebrew names, so the stories spell names the way the streets do (see [Translating it](#translating-it)). The street index never reads the translation.

The app bundles the map, street shapes and style that the manifest names when it builds, and downloads the stories (see [On a merge to main](#on-a-merge-to-main)).

## What runs in CI and what's run by hand

| Step | Runs | Why |
| --- | --- | --- |
| `check` | In CI on every pull request | Lints and tests the code on a small hand-made map, so it needs nothing from outside |
| **Refresh OpenStreetMap data** | In CI, on the first of each month, or when started by hand from the Actions tab | OpenStreetMap changes every day, so new data comes in on purpose, in a pull request you can review, rather than with whatever else merges |
| `download-osm`, `build-map`, `build-street-shapes` | In CI's **publish-map** job, after a merge to `main` that changes their code, the pinned extract or `data/lookup/street-index.json`, or when started by hand from the Actions tab | The extract is too large to commit, so CI builds from the pinned one and uploads the results to R2. On `main`, the manifest then points to them |
| `fetch-street-guide` | By hand, on your own computer | The guide is a 2005 book that rarely changes, the streets named since then come a few a year, and the parsed text is reviewed in a pull request. The municipality's site turns away cloud machines |
| `fetch-street-register` | By hand, on your own computer | data.gov.il turns away some cloud machines. The register changes only when streets are named |
| `translate-street-guide` | By hand | Each run costs money, and the translation is reviewed in a pull request |
| `record-stories` | By hand, from the **Record stories** workflow in the Actions tab | Each recording costs money, and is listened to before it ships |
| `add-image` | By hand, or by Claude when asked | Someone has to choose the image and look at the crop. It uploads the image to R2, and the list is reviewed in a pull request |
| `build-stories`, `build-manifest` | In CI's **publish-manifest** job, after publish-map, on a merge to `main` that changes the translation, the recordings, the images, the street index, the map, the style or their code, or when started by hand from the Actions tab on `main` | The app downloads the stories and the map, so they're published from `main` only, after review, and reach installed apps without a new release |

They're all in one Python project because they share code, and the street shapes build uses the register and the guide.

### Checking new streets

A street with no row in `data/lookup/street-index.json`, because it's new in OpenStreetMap or was renamed there, gets one from `./go build-street-index`, which the refresh workflow runs. Without it, the street shapes build fails until the street has a row. Its ID comes from the register and its story from the guide, each matched by the `"same name"` or a `"similar name"`, or else it gets an ID of our own (`"own"`) or no story (`"none"`). Its English name is OpenStreetMap's. Unless both its ID and its story matched by the same name and it has an English name (or is a numbered street), the row says `"draft": true`, for a person to check. The street shapes checks fail while any street's row is a draft, and so does `./go check`, so nothing unchecked is published.

The refresh workflow's pull request brings in the new rows, and its description lists each one with its ID, story and English name, how each was matched, and whether it's a draft. How a row matched is only in that list, not in the street index. It also lists the streets in the last published street shapes that are no longer in OpenStreetMap, leaving out any whose ID a street still in it has, such as a respelling that found the same ID. They're usually renames: give the renamed street's new row the old row's ID, so people who walked it keep it walked (`./go build-street-index --previous` and `--report` make the same lists locally). The rows are drafts: most of `data/lookup/street-index.json` has been fixed by hand or with Claude since, and running the command again never redoes a row. On its branch, for each row with `"draft": true`, fix the `id` (see [Street IDs](#street-ids)) or the `story` (see [Matching it to the streets](#matching-it-to-the-streets)) if they're wrong, check the `name_en` against the rules in [English names](#english-names), and remove `"draft"`. Pushing that runs CI on the pull request. If the street is new in the register too, run `./go fetch-street-register` on your own computer first.

Rows are never changed or removed once they're there, so a street keeps its ID and story when the guide or the register changes. A new copy of the guide needs `./go translate-street-guide` run again, which only redoes the entries that changed, and the committed checks fail if a row's entry is no longer in the guide.

## Running it

It runs in Docker, so the only thing to install is [Docker](https://docs.docker.com/get-docker/). `Dockerfile` pins the Python environment: Python, [uv](https://docs.astral.sh/uv/) and the locked dependencies. Planetiler runs in its own container, from its official image pinned in `docker-compose.yml`. Both mount the repo. `./go`, beside them in `pipeline/`, is a small bash script of shortcuts for every pipeline command: run it with no arguments to list them. It works from any folder, with paths relative to `pipeline/`, and CI runs the same commands as `pipeline/go`. From `pipeline/`:

```sh
./go check               # lint, check formatting, type check and test, as CI does
./go format              # format the code
./go test -k sea         # run some tests; arguments go to pytest
```

`./go test` first builds a small test map from the hand-made extract in `tests/osm_fixture.py`, through the same four steps, and the tests check it. Running pytest on its own needs that map, so use `./go test`. Each command rebuilds the Python image first if its Dockerfile or dependencies changed.

The code is in `src/derech_agav_pipeline/`, one package for each part of the pipeline. Its tests are in `tests/`, in a folder for each package, and run on small hand-made data. The checks in `checks/`, one folder for each built file, run on the real files after the command that builds them, not with `./go test`.

For anything else, `docker compose run --rm pipeline <command>`, from `pipeline/`, runs it in the image, with paths relative to `pipeline/`.

## The map

`build-map` builds the offline Tel Aviv map, `tel-aviv.pmtiles`, from an OpenStreetMap extract with [Planetiler](https://github.com/onthegomap/planetiler) ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)):

```sh
./go download-osm        # the pinned OpenStreetMap extract for Israel, to pipeline/israel.osm.pbf
./go build-map           # writes pipeline/out/tel-aviv.pmtiles and checks it
```

`./go build-map` runs five steps, each in its own container: `build-sea` (Python) builds the sea from the coastline, `build-city-edge` (Python) builds the land outside Tel Aviv-Yafo and the city limit from its municipal boundary, so the style can set the city apart from its neighbours, `name-streets` (Python) copies the extract with each street's English name from `data/lookup/street-index.json` in place of OpenStreetMap's `name:en`, so the map labels streets with the same names as the app, and without the Hebrew name of a numbered street, so it gets no label (see [English names](#english-names)), and puts each street's ID in a `street_id` tag on its ways, only those in the street shapes, so the app can color in the streets you've walked and not the ones with the same name in the next town, Planetiler builds the tiles from that copy with the schema in `src/derech_agav_pipeline/map/planetiler.yml`, which also sets the map's bounds and zooms, and `check-map` (Python) checks the result. They share files through the mounted repo. Then the checks in `checks/map/` check the real map: that real streets have our English names and their IDs, the sea and beaches are where they should be, Ramat Gan is outside the city, and it fits the 20 MB size budget. To upgrade Planetiler, change its image version and digest in `docker-compose.yml`.

The map isn't committed to the repo ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)). The **publish-map** job of the Pipeline workflow builds it from the pinned extract, checks it and uploads it to Cloudflare R2 ([ADR 0028](../docs/adr/0028-keep-map-files-on-r2-by-content-hash.md)). Each file is stored under its own SHA-256, such as `app/map/<sha256>.pmtiles`, under `app/` with everything else the app downloads, so a URL always gives the same bytes. It runs when a change to the map build or the pinned extract merges to `main`, or when you run the Pipeline workflow by hand from the Actions tab, on any branch. On `main`, the publish-manifest job then points the manifest's `map` entry to it (see [Publishing the stories and the map](#publishing-the-stories-and-the-map)). A map built on a branch is uploaded, and its summary gives its hash, but the manifest never points to it.

### The OpenStreetMap extract

Every build uses the extract that `data/raw/osm.properties` pins, by URL and SHA-256 ([ADR 0029](../docs/adr/0029-build-the-map-from-a-pinned-openstreetmap-extract.md)), so a build of the same commit always gives the same map and street shapes, wherever it runs. `./go download-osm` downloads it and checks it. Geofabrik only keeps today's extract, so the pinned ones are kept on R2, as `raw/osm/<sha256>.osm.pbf`.

The **Refresh OpenStreetMap data** workflow brings in new data. It runs on the first of each month, or by hand from the Actions tab. It downloads today's extract from Geofabrik (`./go download-latest-osm`), uploads it to R2, builds the map and street shapes from it to check them, and opens a pull request that changes the pin, saying whether the checks passed. If the extract hasn't changed, it does nothing. See [Checking new streets](#checking-new-streets) for what to do with the pull request.

## The street shapes

`build-street-shapes` builds `streets.geojson`, the street shapes the app matches your location against to work out which street you're on ([ADR 0005](../docs/adr/0005-detect-the-current-street-on-the-phone.md)), from the same extract as the map. The map's tiles are too simplified for that ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md)).

```sh
./go download-osm        # if you haven't already
./go build-street-shapes # writes pipeline/out/streets.geojson and checks it
./go build-street-index  # adds rows to data/lookup/street-index.json for new streets, to check
```

Each feature is one street: the OpenStreetMap ways with the same Hebrew `name`, counting the Hebrew geresh and gershayim (׳ ״) as a plain apostrophe and quote mark, since OpenStreetMap spells some streets both ways, in one place, joined into a `MultiLineString`. Ways more than about 800 m from every other way with their name are a separate place, such as Bilu Street in Jaffa and in the centre, so walking one doesn't color in the other; the gaps between OpenStreetMap's pieces of one road are shorter ([ADR 0044](../docs/adr/0044-split-same-named-streets-far-apart-into-places.md)). Each feature has its permanent `id` (see [Street IDs](#street-ids)), `name`, and `name_en` (its English name from its row in the street index, or `null`; see [English names](#english-names)) and `neighborhoods` (the names of those it's in; see [Neighborhoods](#neighborhoods)) properties, only what the app reads. It has only walkable highways, so no motorways or trunk roads, and no service roads with names that describe them, like the Central Bus Station's ramps ("Floor 2") and car park entrances, and only streets inside Tel Aviv-Yafo's municipal boundary from OpenStreetMap; a way that crosses the city line is kept whole. Next to the features, a `city` member holds Tel Aviv-Yafo's municipal boundary, simplified to within about 10 m, so the app can tell when you're outside the city. Apps that only read the features pass over it. The code is in `src/derech_agav_pipeline/street_shapes/`, and the checks in `checks/street_shapes/` check the real file: that well-known streets are there with English names, that the neighbouring towns aren't, that the city limit has the city inside it and its neighbours outside, that no street's row is a draft, that well-known streets are in the right neighborhoods and nearly every street with a story is in one, and that it fits a 5 MB budget.

The publish-map job uploads `streets.geojson` to R2 with the map, and the manifest's `map` entry names it with the map.

The file isn't committed. The **publish-map** job builds and checks it too, and uploads it with the map.

### Neighborhoods

`data/lookup/neighborhoods.json` lists the neighborhoods the app counts your streets in. Each has our English `name` and, in `osm`, the OpenStreetMap areas that make it up, such as `way/803468682`. We choose and name them by hand, because OpenStreetMap splits some neighborhoods into parts nobody has a name for, such as the Old North, draws some areas on top of others, and includes a few parks and industrial zones. An area can be a place, a boundary or a kind of land use, such as Atidim, which is an industrial zone. To rename, merge or split one, edit the file.

A street is in every neighborhood with at least 150 m of it, or a quarter of it, so a long street counts in each one it runs through. A street along the line between two is in both. `./go build-street-shapes` prints how many streets with a story are in each neighborhood, and which are in none. It fails if an area has gone from OpenStreetMap: find what replaced it on [openstreetmap.org](https://www.openstreetmap.org) and change its ID in the file.

## Street IDs

The app saves the streets you've walked by ID, so each street has an ID that never changes ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md), [ADR 0027](../docs/adr/0027-street-ids-from-the-national-street-register.md)). OpenStreetMap has no ID for a street, only for its ways, which are split and merged all the time. So a street's ID is its code in the national street register, which the Population and Immigration Authority publishes [on data.gov.il](https://data.gov.il/he/datasets/population_authority/israel-streets-synom), with other names for each street, such as old spellings, and the number a street had before it was named.

`fetch-street-register` saves Tel Aviv-Yafo's rows of the register to `data/raw/street-register.json`, sorted by code. Each row is a `code`, the street's `official_code`, and a `name`: the row whose code is the official code has the official name, and the others are other names for it. The register changes when streets are named, so run this by hand now and then, and commit the result. data.gov.il turns away some cloud machines, so run it on your own computer:

```sh
./go fetch-street-register  # rewrites pipeline/data/raw/street-register.json
```

`build-street-index` gives every street that has no row in `data/lookup/street-index.json` an ID, in a new row, keeping the rows already there. Each row is the street's `id`, its Hebrew name in OpenStreetMap in `name_osm`, its story in `story`, by the guide entry's ID (see [Matching it to the streets](#matching-it-to-the-streets)) and its English name in `name_en` (see [English names](#english-names)), and `"draft": true` if a person still needs to check it. A name on separate places has a row for each, with the same story and English name; its places are numbered from the longest and take its rows in order of ID, so the longest keeps the register's code, and `build-street-index` gives a new place an ID of our own. The ID is matched like this:

1. `"same name"`: the street's name is an official or other name in the register.
2. `"similar name"`: the names are the same once Hebrew points, punctuation, word order, titles like "הרב", and ו and י are set aside, and then street types like "סמטת" too, as long as only one code fits.
3. `"own"`: anything else, like bridges, most squares and newly named streets, gets an ID of our own, from 100000 up, so it can't clash with a code.

A new row is a draft unless its ID and its story both matched by `"same name"` (see [Checking new streets](#checking-new-streets)).

Streets that share a code share the ID only if they touch, or nearly (within 100 m, since pieces of one street in OpenStreetMap often stop short of each other), so that they're really one street in pieces, like ז'בוטינסקי and שביל ז'בוטינסקי. Separate places with one name get their own IDs, since walking one shouldn't color in the other: the place with a street whose name is in the register keeps the code. To fix a row, change its `id` to the right `official_code`, or to a new ID of our own. Rows are never changed or removed once published, even if the street leaves OpenStreetMap, so an ID never changes meaning. A renamed street gets a new row, which usually finds the same code through the register's other names.

## English names

Each row of `data/lookup/street-index.json` has the street's English name in `name_en`, which the app shows and says and the map labels the street with ([ADR 0030](../docs/adr/0030-our-own-english-street-names.md)). A new row takes the commonest `name:en` of its ways in OpenStreetMap. OpenStreetMap's English names have typos, names written surname first and the odd wrong person, and the city's own English names are in capitals and surname first, so a person checks each one, and changes it by hand where it breaks these rules:

- A street is just its name, as people say it: Dizengoff, not Dizengoff Street.
- Other kinds of street say what they are, in English, after the name: Rothschild Boulevard (שדרות), Habima Square (כיכר), Namir Road (דרך), Antebi Alley (סמטת), Reading Path (שביל, משעול), Wauchope Bridge, Carlebach Tunnel, Ayalon Promenade (טיילת) and Cinematheque Plaza (רחבת).
- People are given name first. OpenStreetMap's spelling stays unless it misspells how a well-known person wrote their own name: Shimon Avidan, Oskar Schindler, Yigal Allon, Elisabeth Bergner, Schnitzler. A Russian -ov stays -ov (Sokolov, not Sokolow), and a famous street keeps its usual spelling (Shenkin, Levinsky).
- A person's initials in the Hebrew name are written out: Shmuel Yosef Agnon for ש"י עגנון, not S.Y. Agnon.
- Titles in the Hebrew name are kept, in English: Dr., Prof., Rabbi (for הרב and רבי), Judge and General. Talmudic sages keep Rav, Rabban and Rabbenu.
- Everything else stays in Hebrew, written as OpenStreetMap mostly writes it, with ה as Ha joined to the next word: HaYarkon, HaHagana Road, Shaul HaMelech, Haggai HaNavi, Binyamin MiTudela. English is used only where people already know the English name: King George, Jaffa, Tiberias, Plato, Aristotle. The story can explain a Hebrew name. Where א or ע splits a doubled vowel, an apostrophe goes between them (Ya'akov, Ze'ev, Be'er Sheva, HaMa'apilim), so English readers don't read one long vowel; other vowel pairs run together (Noam). The sound in "shy" is written ai (Shai), and the sound in "way" is written ei (Hei, Meitav), as are construct endings (Chachmei, Chasidei). Zion and Israel in a Hebrew phrase are Tzion and Yisrael (Chovevei Tzion, Am Yisrael Chai), but a city, a school or a person keeps its own spelling (Rishon LeZion, Mikve Israel, Israel Galili). צ is written Tz (HaChalutzim), and both כ and ח are written Ch (HaMelech, Chaim), unless a name has a set English spelling (Bar Kokhba, Smuts, Noah, Hebron, Yitzhak), is the usual English name of a place in Israel (Hadera, Tel Hai, Nahal Oz), is Arabic (Naguib Mahfouz), or is how a well-known person wrote their own name (Hannah Szenes, Nahum Gutman).
- A numbered street has no English name, whether its number is in digits, like 1019, or in Hebrew letters, like נ"ה (55), so the map doesn't label it. The guide's entries for the ones in letters only say which number it is, so they have no story either. Some names only look like numbers and keep both: נ"ס is Nahum Sokolov's initials, and הל"ה remembers 35 people.

`tests/street_index/test_committed_streets.py` checks the parts of this a test can: that every named street has an English name, with no "Street" and no words in capitals, and that rows with one ID, which are pieces of one street that OpenStreetMap may spell two ways, have one English name, give or take a kind of street after it (Nordau Boulevard and Nordau Alley). The street's English name comes from the Hebrew name, OpenStreetMap and the guide's Hebrew entry, not from the translation, so the street index doesn't depend on the translation.

## The street guide

`fetch-street-guide` fetches the Tel Aviv-Yafo Municipality's street guide (*מדריך הרחובות*) from its Hebrew [Wikisource copy](https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו), and the municipality's PDF of the people streets have been named after since then, and parses them into `data/raw/street-guide.json`, the text the stories start from ([ADR 0018](../docs/adr/0018-content-sources-and-credits.md), [ADR 0031](../docs/adr/0031-streets-named-since-2005-from-the-municipality-s-pdf.md)). The guide is a 2005 book that rarely changes, so the parsed file is committed: later steps and reviews work from it, and CI doesn't need Wikisource or the municipality's site. Run this by hand on your own computer when you change the parser, to take in Wikisource's edits, or when the municipality adds streets to the PDF, and commit the result:

```sh
./go fetch-street-guide  # rewrites pipeline/data/raw/street-guide.json and checks it
./go fetch-street-guide --since-2005 since-2005.pdf  # the same, with a copy of the PDF you downloaded, in pipeline/
```

The municipality's site turns away cloud machines, and may turn away a script too. If the download fails, download "רחובות משנת 2005" from the [street guide page](https://www.tel-aviv.gov.il/Visitors/KnowTelAviv/Pages/streets.aspx) in your browser, put it in `pipeline/`, and pass it with `--since-2005`. Fetching takes the latest revision of every Wikisource page, so it also undoes any fix made by hand to the book's entries in `data/raw/street-guide.json`; check the diff.

The guide has one Wikisource page per letter, and `src/derech_agav_pipeline/street_guide/fetch.py` asks the MediaWiki API for the latest revision of each in one request. Every entry records the `revision` it came from, so if a rebuild picks up an edit on Wikisource, the diff of `street-guide.json` shows it.

Each entry is one heading in the guide, with:

- `id`: the entry's permanent number, which everything else uses to point to its story ([ADR 0043](../docs/adr/0043-give-each-story-a-permanent-number.md)). A fetch keeps each entry's ID: an entry keeps the ID of the one in the last fetch with the same heading and text, or else the same heading, or else the same text, as when a heading is fixed. Any other entry gets the next number after the file's `last_id`, the highest ever given, so an ID is never given to another entry, even once its entry is gone. Check new IDs in the diff: a renamed entry whose text changed too gets a new one, and needs its old ID back, by hand, so its streets, recording and image still find it.
- `name`: who or what the entry is about, as the guide writes it, usually "surname, first name". The guide isn't consistent: the א page puts first names first, and ב and ג leave out the comma.
- `other_names`: anything in brackets, such as a birth name, and `street_type`: the kind of street when the heading says, such as סמטה or שדרות.
- `born` and `died`: the years in the heading, or `null`. A heading that gives a century instead, as in "המאה ה־17", has neither, and the century is left out of the name.
- `see`: for a heading that only points to another entry ("– ראו"), the entry it points to. Pointers have no text. An alley or square with no text of its own, like "שמעון בר יוחאי [סמטה]", points to the street it's named with, and an entry whose only text is "ראו לעיל" (see above) points to the entry before it, and so does an entry whose only text is "ראו X". The PDF copy lost the heading markup of some pointers, leaving them as lines like "בחור אליהו – ראו אליהו בחור" inside the entry before, so those lines are split out as pointers, and any text after one is the entry whose heading was lost. Empty copies of a heading are left out.
- `text`: the entry as plain Hebrew paragraphs, without wiki markup. The printed guide's asterisks, which mark a word with an entry of its own, are left out.
- `letter` and `revision`: the page and revision it came from.

The entries for the streets named since 2005 come after the book's, from the PDF, which the municipality links from its [street guide page](https://www.tel-aviv.gov.il/Visitors/KnowTelAviv/Pages/streets.aspx) with the same terms and credit as the book. The file's `since_2005` says where it is. They have the same fields, with `revision` `null`, `letter` the first letter of the name, and no pointers. The PDF writes names "surname first name", with a title after a comma, as in "ניסים יצחק, רב". An entry with the same name as one in the book, such as Lili Menachem, updates the book's entry where it stands, since the PDF is newer: it keeps the book's name and letter, so the streets that tell it still find it, and takes the PDF's text and years, with `revision` `null`. `src/derech_agav_pipeline/street_guide/since_2005.py` reads the PDF's text with Poppler's `pdftotext`, which is in the pipeline's Docker image, and splits it into entries: each entry is a paragraph that starts with a heading, the name, other names in brackets and years, then a dash. A paragraph that doesn't start with a heading carries on the entry before, as when an entry runs onto the next page. Like the PDF copy of the book's later letters, `pdftotext` moves numbers and the punctuation round them about, as in "( – )2003-1919" for "(1919-2003) –" and "ב .1906-" for "ב-1906.", so the parser puts them back.

Letters נ to ת were pasted into Wikisource from the PDF without tidying, so the parser strips their hidden direction marks, copes with jumbled brackets and commas, and moves spaces and punctuation back to the right side of numbers, as in "ב־ ,1954לא" for "ב־1954, לא". On every page it puts ranges of years low to high, which the guide writes high to low, and drops the asides Wikisource's editors added that link to Wikipedia. Wikisource's footnotes are left out, but a few photo captions in the guide come through as entries. `./go fetch-street-guide` then runs the checks in `checks/street_guide/` on the new file: about 1,900 entries from the book and 170 from the PDF, each with a name and text, no markup left, tidy punctuation, and some well-known entries. It isn't published to the app. Matching entries to streets comes next (see [Matching it to the streets](#matching-it-to-the-streets)).

### Translating it

`translate-street-guide` translates the guide's entries into English with Claude, into `data/processed/street-guide.en.json` ([ADR 0023](../docs/adr/0023-translate-the-street-guide-with-claude.md)). Each run costs money, so it's run by hand, not in CI, and the result is committed and reviewed in a pull request. It needs an Anthropic API key in `ANTHROPIC_API_KEY`:

```sh
export ANTHROPIC_API_KEY=...
./go translate-street-guide 'לסל, פרדיננד' 'נורדאו, מקס, ד"ר'  # only these entries, by Hebrew name
./go translate-street-guide                                    # every entry not yet translated
```

To run it without your own computer, start the **Translate street guide** workflow from the Actions tab on your branch. It uses the `ANTHROPIC_API_KEY` repository secret and commits the result back to the branch, even if the run fails partway.

Each English entry has the `id` and Hebrew heading (`he_name`) of the entry it translates, its English `name` and `text`, and an `input_hash` of the Hebrew, the prompt and the model. A run skips entries whose hash is already in the file, so after a parser fix or a Wikisource edit it only translates the entries that changed, and it drops translations of entries that are gone. A run for only some stories keeps the others' translations even when their Hebrew has changed, and lists them as kept out of date, so a run without names translates them again. Each entry the app plays also has the `subgroup` its story is in, put there by hand (see [Story groups](#story-groups)), which an entry translated again keeps. Changing the prompt or the model in `src/derech_agav_pipeline/street_guide/translate.py` changes every hash, so the next run translates everything again. Pointers to other entries have no text and aren't translated.

The same run then respells names in the English to follow the streets' English names in the [street index](#english-names), so the story of the street called Aviasaf isn't about "Abiasaph". For each entry it tells Claude the English names of the streets named after it, and of the other streets whose Hebrew name, official name in the register, or namesake's surname appears in the Hebrew text. Claude answers with only the names to respell, such as "Abiasaph" to "Aviasaf", and the code makes those changes to every whole word in the entry's `name` and `text`. Only people's names are respelled, and only their spelling: places, groups and words such as "Haganah" and "Beersheba" stay as the translation has them, and so do other forms of a name, such as "King Saul" and "Avicenna", even though their streets are HaHagana, Be'er Sheva, Shaul HaMelech and Ibn Sina. It asks about eight entries at once, prints every change as it makes it, to check in the pull request, and saves after each entry, so a stopped run carries on where it left off. Each respelled entry has a `spellings_hash` of the street names it followed, the respelling prompt and the model, so a run only respells again the entries whose streets have been renamed, or that were translated again. The prompt is in `src/derech_agav_pipeline/street_guide/respell.py`. Last, without Claude, each story's title takes its street's spelling where they're the same words spelled another way, such as Zikhron Ya'akov for the street Zichron Ya'akov, and so does the text wherever it has the title. A respelled title of more than one word changes in every other story too, so the stories that mention Hovevei Zion say Chovevei Tzion, like its street. A one-word name, such as Joel, can be someone else, so it doesn't spread, unless it's a Hebrew name starting with Ha (HaTechiya). A translated title (Hyssop for the street Ezov), another form of a person's name (Max Bodenheimer for Dr. Bodenheimer), or a word the street gives Ha to (Shofar for HaShofar) stays. No title starts with initials, which `./go test` checks, so write the first name by hand if a translation brings them back, and bring its `opening_hash` in step if the opening still fits, so it isn't written and recorded again.

Then the run writes the sentence or two each story opens with, which say which street you're on and who or what it's named after, and reads on into the story: "Ezov is Hebrew for hyssop, a strongly scented plant." The app shows and says it in place of the start of the text, which often begins with a fragment such as "Poet, writer and translator." For each story told on a street, Claude gets its English title and text, the English names of all its streets, and one of a few shapes to begin with ("Bialik Street is named for...", "Bialik Street remembers..."), picked from the story's name, since stories written one at a time otherwise all begin alike, and answers with an `opening` and `replaces`, the exact start of the text the opening takes the place of, or nothing. A story told on more than one street, such as Shabazi and Shabazi Alley, names them all, so one recording works on any of them. Claude takes in a fragment or short sentence, keeping its words, in the first sentence or as a second one ("He was a poet, writer and translator."), and otherwise just names the street and who or what it's named for, and leads into the text as it is. An opening is left out, and printed, if the text doesn't start with what it replaces, if it ends a sentence where the text goes on with the same one, if it replaces nothing and says five words in a row that the text right after it says again, or three of the facts its first sentence gives (words other than the story's title, its streets and words like "named" and "Hebrew"), so "Balfour Street is named for Lord Balfour, Prime Minister of Britain from 1902 to 1905" can't come before "Prime Minister of Britain (1902–1905)...", if it drops any word that matters from what it replaces (small words like "and" and "the" aside), so the story never loses a fact, if it doesn't name each street (give or take a kind of street, so "Nordau Boulevard and its alley" will do), if it's longer than 40 words, or if it has an em dash or interpunct. The opening sits beside the text rather than in it, so translating or respelling the text again doesn't lose it, and each has an `opening_hash` of the story's English and its streets, so a run only writes again the openings whose story or streets have changed, or that no longer pass the checks. A new prompt or model doesn't write every opening again, since that costs money: to have a run write some again, delete their `opening_hash`. The prompt is in `src/derech_agav_pipeline/street_guide/opening.py`.

### Pointed names

The stories are to be recorded with Gemini's Sadaltager voice ([ADR 0024](../docs/adr/0024-narrate-with-gemini-tts-names-in-pointed-hebrew.md)). An English voice reads "Rachel" as the English name and guesses at "Shabazi", so the text it reads has Hebrew names and places written in Hebrew letters with vowel points, inside the English sentence: "רָחֵל Street is named for a poet...". The points stop the voice guessing between sounds such as b and v.

`data/lookup/word-pointing.json` is the one list of them, kept by hand or by asking Claude to edit it, not by a command, from the English form in the stories to its pointed Hebrew, so each name is said the same way in every story and checked once. Review it in pull requests like story text. `spoken_text()` in `src/derech_agav_pipeline/street_guide/spoken.py` builds the text a story is recorded from: its opening in place of the start of the text it replaces, as the app shows it, with every name on the list in pointed Hebrew, longest first, as whole words, and not inside a longer name joined by a hyphen or apostrophe, as "Ben" is in "Ben-Gurion" (a possessive's "'s" can follow). Matching is case sensitive, so "Him", for the army corps, isn't "him", and a name written two ways, such as "Midrash" and "midrash", has an entry for each. The text shown in the app keeps the English names.

What goes on the list:

- Hebrew names of people and places, as Israelis say them: Ya'akov, Kinneret, Neve Tzedek, Tel Aviv, and foreign surnames Israelis say their own way, such as Dizengoff and Lilienblum.
- Not familiar English forms of names: Jerusalem, Jaffa, Tiberias, Jacob, Joseph, Moses, Aaron, Abraham, Joshua, Judah, Gideon, Daniel, David and Zion stay English. Modern Israelis keep their Hebrew first names, so the list has full names such as David Ben-Gurion, and Hebrew phrases stay whole, such as Magen David Adom and Hovevei Zion, as the text has them. Less familiar biblical names and places are said in Hebrew, such as Nehemiah, Zebulun, Safed and Shechem, and so are places that sound much the same in both, such as Hebron.
- Names the text puts after "the" are pointed without the Hebrew article הַ, so "the Haganah" is not said "the HaHaganah": Haganah, Histadrut, Technion, the Netziv.
- Write ג׳, ז׳ and צ׳ with the geresh mark (׳) right after the letter, before its vowel, as in סֶג׳ֶרָה: with an apostrophe the voice said Sejera as "Segera".
- Write a שׂ that starts a word before a shva, as in Sde and Sderot, with ס instead (סְדֵה דֹּב): the voice read שְׂדֵה as "Sh'de". Likewise a name the voice says wrongly in English, such as Spinoza ("Spinotza"), gets pointed Hebrew that sounds as it should (סְפִּינוֹזָה).
- Mark a ב said as b with a dagesh, even where the grammar leaves it out, as in Bar Kokhba (כּוֹכְבָּא): without it the voice said "Kochva".
- If the voice puts a sound between two consonants, as when it said Goldmann as "Goldschman", leave out the shvas (גּוֹלדמַן).
- A name the voice stresses wrongly whatever its pointing is respelt in Latin letters with an acute accent on the stressed vowel, as Arlosoroff is "Arlózorov": a meteg or an English spelling didn't move the stress reliably. So is a name that sounds better respelt than in Hebrew letters, as Zangwill is "Zángvil".
- A name set to `null`, such as Allenby or Theodor, is said in English. Listing it records that it was decided. A longer English phrase set to `null` keeps the names inside it English too, as "Port Said" does for the Hebrew name Said.
- The name alone, not its possessive: "Alterman", not "Alterman's".
- One spelling per name in the text, where it's one person or place: Achuzat Bayit, not Ahuzat Bayit as well. Different people keep their own spellings, such as Mordechai Rabinovich and Yehoshua Rabinowitz.
- Pointing follows modern Israeli speech. Where the guide points a name, as in its heading "אֲבוּקה", start from that.

To add or fix names, edit the list by hand, or ask Claude to read the stories you're about to record and add the names they need, following the rules above. A run of `./go test` checks the list is sorted, and that every name is letters only and every Hebrew form is pointed on every word, or respelt with a stressed vowel. Changing a name's pointing changes the recording hash of every story that says it, so only those stories are recorded again.

### Recording the stories

The stories are recorded with Gemini's text to speech, model `gemini-3.8-flash-tts`, voice Sadaltager, with the style in `src/derech_agav_pipeline/recordings/record.py` ([ADR 0024](../docs/adr/0024-narrate-with-gemini-tts-names-in-pointed-hebrew.md)). `./go record-stories NAME...` records the named stories, by English or Hebrew name or story ID (two stories can share a name, but not an ID), from their spoken text (see [Pointed names](#pointed-names)). Gemini ends every take with a fifth of a second or so of loud noise, sometimes straight after the last word, so the step cuts it, by loudness, and any silence before it, then fades in over 20 ms, since a take can start mid-word at full volume, and out over 30 ms and adds half a second of silence before and after, so a story doesn't launch straight in or stop dead. Gemini sends a WAV file, so the step reads its samples, not its header, which would play as a click. It asks for the takes through Gemini's [Batch API](https://ai.google.dev/gemini-api/docs/batch-api), 25 stories to a batch (`--batch-size` changes that), sending every batch at once and waiting for them together, with each batch's re-takes sent as soon as its checks are done: a batch costs half as much as asking for each take on its own and isn't held to the limit of about 100 requests a day. A batch usually comes back in a few minutes, but Gemini allows it up to a day, so the step waits up to 5 hours for each and then gives up. It says when it sends each batch, and every five minutes while it waits, how far the batch has got ("running, 12 of 25 done"), so the run's log shows it's still going. A story whose take fails is printed and left out, to record again later. Each take is then checked, in `src/derech_agav_pipeline/recordings/check.py`: Gemini (`gemini-3.8-flash`) listens to it beside its text, as the app shows it and as it was recorded, with its names in pointed Hebrew, and lists any name or word said differently from how it's written ("el Parchi" for HaParchi), left out or said twice, and a take far slower or quicker than the voice's usual 13 or so characters a second is flagged too, as a take that says its text twice is. A flagged story is taken again, up to four more times (`--retakes` changes that), and the take with the fewest problems is kept. One still flagged keeps its `problems` in `data/processed/recordings.json`, each with what was `written` and what was `heard`. It says each story as it's recorded, with any problems, and each one it takes again. It writes each recording into `out/recordings/` twice, each file named by its SHA-256: a 64 kbit/s mono MP3, which is the original, and a 24 kbit/s Opus, about a third of the size, which is what the app downloads and plays. (The recordings made before 30 December 2026 have an Opus made from their MP3, as Gemini's own audio wasn't kept.) It lists it in `data/processed/recordings.json`, by the story's ID, with the MP3's `sha256` and the Opus's `opus_sha256`, which say where they are on R2 (`app/audio/<sha256>.mp3` and `app/audio/<opus_sha256>.ogg`), length in seconds, `recording_hash` and `recorded_at`, when it was recorded, in UTC.

Gemini's own audio isn't kept, so the MP3s are the best copies there are: never delete an MP3 that `recordings.json` lists. A story whose entry has no `opus_sha256` plays its MP3, so if an Opus sounds wrong in the app, take that field out of its entry: once that merges, phones download the MP3 instead, with no new app.

`recording_hash` is a hash of the spoken text, the model, the voice and the style, so a story is only recorded again when one of those changes. Takes differ from run to run, so `--again` records the named stories again anyway, for a better take.

It needs `GEMINI_API_KEY`, and costs money, so it's usually run from the **Record stories** workflow in the Actions tab, on a branch: give it the stories, one per line, and tick "again" for a new take. The workflow uploads the new recordings to R2 and commits `data/processed/recordings.json` back to the branch, for the pull request to be listened to on the review page before it merges. The app gets the new recordings once the pull request merges and the stories are published.

To listen to them, open the link in the run's summary: a web page on R2, `review/<branch>.html`, with every story the branch has recorded, its audio, the text the app shows and the spoken text. Stories whose take still has problems come first, with what was written and heard, then the rest, newest take first, with when each was recorded, in Israel time, and the stories new or re-taken since `main` marked. Recordings made before takes were timed come after, those new or re-taken first. Run the workflow with no stories to only make the page. `./go review-recordings BEFORE` builds the same page as `out/review.html`, marking the stories new or re-taken since `BEFORE`, an earlier `recordings.json`; the page plays the recordings from R2, by their path on the same address, so they only play once the page is on R2 too.

### The images

Each story shows an image of who or what it's about, painted with Gemini ([ADR 0050](../docs/adr/0050-paint-every-storys-picture-with-gemini.md), [ADR 0051](../docs/adr/0051-keep-the-pictures-on-r2.md)). [Gemini images](../docs/gemini-portraits.md) has the style, its prompt and how to make one. The finished images are on R2, like the recordings, as `app/images/<sha256>.webp`. `data/lookup/images.json` lists them by the story's ID, with only:

- `sha256`: the original's SHA-256, which is its name on R2. To look at one, open `https://files.derechagav.com/app/images/<sha256>.webp`.
- `small_sha256`: the SHA-256 of the smaller file, on R2 in the same place, which is the one the app shows. It's the same 768 pixels square, compressed more, so it's about half the size ([ADR 0056](../docs/adr/0056-show-smaller-images-and-keep-the-originals.md)). If one looks wrong, take this line out, and the app gets the original again.
- `caption`, only if something in the image needs explaining: a few words on it, such as `Pelted with etrogs in the Temple at Sukkot`, which the app shows under it. A plain portrait has none. It says what's happening, not who it is, in at most 50 characters, to fit on one line, with no full stop. Give it to `add-image` with `--caption`.

A few stories that no street tells, so the app doesn't have them, list an image too, ready for if a street ever tells them.

A story with no image is left out. To add one, or change the one a story has, save the image into `out/`, which git ignores, and crop it:

```sh
./go add-image 1138 out/liessin.png --part 0.03 0.03 0.94 0.94
```

It crops the image to the `--part` given: the left, top, width and height to use, each as a fraction of the image's. The one above cuts off the pale border Gemini tends to paint, and `--part 0 0 1 1` is the whole image. It makes it 768 by 768 pixels, a little less than the full player shows it at on most phones, makes the original and the smaller file from it, uploads both to R2, each under its hash, and lists the hashes. Look at the copy it saves, which is the smaller file, as `out/images/<id>.webp`, and run it again with another part if the crop is wrong. Without a part, it crops square around the face, when OpenCV finds one, or else to the top of a tall image or the middle of a wide one.

The tests in `tests/images/test_committed_images.py` check the list: that each image has its hashes, is for a story, and lists nothing else but a caption that fits on one line.

Uploading needs a Cloudflare API token with the **Workers R2 Storage: Edit** permission, in `CLOUDFLARE_API_TOKEN`. In Claude's cloud sessions the token is a network secret for `api.cloudflare.com`, which the session can use but not read, so there `CLOUDFLARE_API_TOKEN` can be anything.

Commit `images.json` on a branch and open a pull request. The image goes live when it merges. Nobody sees it before that, since only the list points to it. A story's new image has a new hash, so apps download it.

If you try again, the image you didn't want can be deleted from R2, both its files, as long as their hashes were never on `main`. One whose were may still be on its way to someone's phone, and is worth keeping, as putting back its entry in `images.json` puts the image back:

```sh
curl -X DELETE -H "Authorization: Bearer $CLOUDFLARE_API_TOKEN" \
    https://api.cloudflare.com/client/v4/accounts/<account>/r2/buckets/derech-agav/objects/app/images/<sha256>.webp
```

### Matching it to the streets

When `build-street-index` adds a row for a new street, it also links the street to its entry in the guide, by comparing their Hebrew names, and puts the entry's ID in the row's `story`. The two sources write names differently: "שדרות רוטשילד" in OpenStreetMap is "רוטשילד, בנימין אדמונד דה, הברון" in the guide. So names are compared as sets of words, without Hebrew points, punctuation, street types like "שדרות" or "סמטת", or titles like "הרב" or "ד\"ר". A street matches an entry when:

1. their words are the same (`"same name"`), or else
2. only one entry is similar (`"similar name"`): spelled the same once ו and י are left out, or with the street's words among the entry's, as in "ריינס" and "ריינס, יצחק יעקב". The guide's other names for an entry count here too.

A pointer leads to the entry it points to. An entry whose name another entry shares, like the two called "יעקב", is never matched automatically, since the name can't say which is meant.

A street with no entry gets `null` (`"none"`). A new row with anything but `"same name"` is a draft for a person, or Claude, to check (see [Checking new streets](#checking-new-streets)). To fix one, set its `story` to the entry's `id` in `street-guide.json` (the refresh pull request's list gives each new row's story by ID and heading), or `null` when the street has no entry.

Most streets with no entry are numbered streets, bridges, parks and squares. Most entries with no street are for streets that have since been renamed or aren't walkable, and photo captions the parser took for entries, and about 60 from the PDF of the streets named since 2005 are for streets that OpenStreetMap doesn't have yet, or doesn't have inside the city's walkable streets; a refresh that brings them in matches them as usual.

## The stories file

`./go build-stories` writes `out/stories.json`, everything the app needs about the stories it plays ([ADR 0033](../docs/adr/0033-keep-stories-in-their-own-file-found-by-street-id.md)). It has a `format` number, for the file's shape, the `groups` My Tel Aviv shows the stories in (see [Story groups](#story-groups)), and a `stories` list, sorted by ID, each with:

- `id`: the guide entry's permanent number, which identifies the story (see [The street guide](#the-street-guide)). It isn't shown: the app uses it to play each story once per walk, to list the walk's stories and as the lock screen's media ID. It's a number of our own rather than the English name or the Hebrew heading because the English names aren't unique (two stories are both "Beersheba") and change when names are respelled (Judah Leib became Yehuda Leib), and a few headings head two entries and can change when the guide is fixed. The street index's `story` points to it too. It isn't a street ID: one story can belong to several streets, like Nordau Boulevard and Nordau Alley.
- `name`: the English name of who or what it's about, from the translation.
- `sort_name`: the name My Tel Aviv sorts it by, such as "Dizengoff, Meir" (see [Sort names](#sort-names)).
- `subgroup`: the ID of the subgroup My Tel Aviv shows it in (see [Story groups](#story-groups)).
- `text`: the English text, starting with its opening in place of the words it replaces (see [Translating it](#translating-it)).
- `recording`: the `sha256` and `extension` of the file the app plays, `ogg` or, for a story with no Opus, `mp3`, and its length in `seconds`, from `data/processed/recordings.json`.
- `image`, if it has one: its `key`, the SHA-256 of the smaller file, or of the original if it has none, and its `caption`, if it has one, from `data/lookup/images.json`. A story without one has no `image`.

The file gives no addresses. The app finds each recording at `app/audio/<sha256>.<extension>` and each image at `app/images/<key>.webp`, under the one address built into it, `https://files.derechagav.com`. It checks each recording against its SHA-256. Images aren't checked: HTTPS is enough for an image.
- `streets`: the permanent IDs of the streets whose row in the street index names this entry.

Only stories with a recording and at least one street go in. The app finds the story for the street you're on by its ID, so the street shapes don't say which story a street has. The code is in `src/derech_agav_pipeline/stories/`.

It isn't committed: CI builds it when it publishes the stories (see below), and the app downloads it ([ADR 0035](../docs/adr/0035-download-the-stories-from-the-manifest.md)). Run it yourself to look at the file.

### Sort names

My Tel Aviv lists the stories you've heard in alphabetical order, the way you'd look for them in an index. `build-stories` works out the name each story is sorted by, with the rules in `src/derech_agav_pipeline/stories/sort_name.py`, each time it builds the stories file, so a story that's new or respelled is sorted right without a step of its own:

- Titles at the start, such as Rabbi, Rav, Dr., Lord and King, are left out, and so is "The": Rabbi Akiva is sorted as Akiva, and The Kuzari as Kuzari. A title before a small word or a Hebrew word with Ha is part of the name, so the Rabbi of Bacharach and Rav HaChovel stay as they are.
- A person with a surname is sorted by it, then their given names: "Dizengoff, Meir". A story is about such a person if its Hebrew entry in the guide has dates, or a comma after the surname ("קפקא, פרנץ"). The surname is the last word, with the words of a surname before it, such as Ben, Bar, Even and La ("Ben Gurion, David", "La Guardia, Fiorello"). A small word such as de or von goes after the given names: "Rothschild, Edmond de".
- A person known by their given name is sorted by it: anyone "of" a place, "ben" or "bar" someone, "the" something, a Gaon, a king with a number, or with a Hebrew name with Ha, He or Me (Immanuel of Rome, Klonimus ben Klonimus, Yehuda HaLevi), and anyone with only one name (Plato).
- Everything else is sorted by its name: places, months, words, groups and Talmudic sages.

The rules can't tell everything: some people in the guide have no dates and no comma, a surname can be two words (Lloyd George), and some people are known by their given name (Leonardo da Vinci). `data/lookup/sort-names.json` gives these by hand, by story ID, with the story's English `name`, to tell people which it is, and its `sort_name`. To change how a story is sorted, add or edit its entry. A run of `./go test` checks each entry is for a story, by ID and English name, and that each still differs from what the rules give, so the list only holds what the rules get wrong.

### Story groups

My Tel Aviv shows the stories in groups, such as Places, split into subgroups, such as Kibbutzim. `data/lookup/story-groups.json` lists the groups, in the order the app shows them. Each has an `id`, its `name`, the `color` of its cards, dark enough for white text, the SHA-256 of its `image`, which is on R2 like the stories' images, but only once, as there are too few to make smaller, and its `subgroups`, each with an `id` and a `name`. Each story's entry in `data/processed/street-guide.en.json` names its `subgroup` by ID. All of it is kept by hand.

A story goes in the subgroup for what its namesake is mainly remembered for, as its text tells it. So someone who fought is in War and remembrance even if they were also a Zionist leader, and Ahad Ha'am, a writer, is with the Zionist thinkers. A place people still live in, such as Jerusalem, is in Cities, and one known for its ancient past is in Ancient towns, even if a kibbutz has its name today.

Each group has a picture painted for it (see [Gemini images](../docs/gemini-portraits.md#the-story-groups)). To move a story, change its `subgroup`. To rename a group or subgroup, change only its `name`, so its stories still find it by its ID. A new story needs a `subgroup`: `./go test` fails if a story the app plays has none, or one that isn't listed. `build-stories` puts the groups and each story's subgroup in the stories file, so they can change without a new app ([ADR 0052](../docs/adr/0052-put-the-story-groups-in-the-stories-file.md)).

### Publishing the stories and the map

On a merge to `main` that changes the stories, the map or its style, the Pipeline workflow's **publish-manifest** job, which runs after publish-map, publishes them to R2 for apps to download without a new release ([ADR 0034](../docs/adr/0034-point-the-app-to-the-current-stories-with-a-manifest.md), [ADR 0041](../docs/adr/0041-point-the-manifest-to-the-map.md)). It's the only job that writes the manifest, so publishing one can't undo the other:

1. `build-stories` builds the stories file. It comes out the same for the same stories, so building it when only the map changed leaves it as it is.
2. `build-manifest` checks that every recording and image the stories file lists, the groups' included, is on R2, under `app/audio/`, where Record stories uploads them, and `app/images/`, where `add-image` does, and fails if one isn't. Then it writes the manifest, with the map publish-map just built, or else the map the manifest on R2 names now, and the map style, `src/derech_agav_pipeline/map/style.json`.
3. CI uploads the stories file under its SHA-256, `app/stories/<sha256>.json`, and the style, `app/style/<sha256>.json`, which never change, then the manifest, `app/manifest/v5.json`, last.

The manifest is the only file on R2 that changes, and the only one with a version in its name. Every other file is named by its SHA-256, so a new version is a new file. The manifest is small, cached for five minutes, and says which stories file and which map are current:

```json
{
  "format": 5,
  "stories": {"sha256": "<sha256>"},
  "map": {
    "tiles": {"sha256": "<sha256>"},
    "street_shapes": {"sha256": "<sha256>"},
    "style": {"sha256": "<sha256>"}
  }
}
```

Each is at a path made from its hash: `app/stories/<sha256>.json`, `app/map/<sha256>.pmtiles`, `app/street-shapes/<sha256>.geojson` and `app/style/<sha256>.json`. The style goes with the tiles, so they always arrive as a matching set. The app's code relies on parts of the tiles and the style: the `streets` and `visited-streets` layers by ID, and the Hebrew `name` it colors walked streets in by. A change that only adds things is fine. One that breaks those needs a new manifest format, as below, with the old manifest keeping the last map older apps can read.

The app finds the manifest and every file under one address, `https://files.derechagav.com`. It's our own domain, so the files can move elsewhere by pointing it there, without a new app.

`format` and the `v5` in its address are the manifest's format version, not the stories' version: fixing a story keeps them at 5. They cover everything the manifest points to, the map included, and only go up for a change an installed app can't read, such as renaming or removing a field it uses, leaving it out of some stories, giving it another type or meaning, or renaming a layer of the map; then CI writes both the old and new manifest while older apps are still installed. (Going from 1 to 2, when the addresses left the stories file, only debug builds were out, so the old `app/v1/manifest.json` was left as it was: older builds keep the stories they have and get no more updates. The same went for 2 to 3, when story IDs became numbers, 3 to 4, when a story's `picture` became its `image`, and 4 to 5, when a recording got its `extension`.) A new field an older app can ignore doesn't count. `tests/stories/stories.schema.json` is a [JSON Schema](https://json-schema.org) of the stories file installed apps can read, and a test fails if the file we'd publish doesn't match it, so a change to its shape is always made on purpose. The schema allows no fields it doesn't list, so adding one means updating it too, though not the format. Running the Pipeline workflow by hand from the Actions tab, on `main`, builds the map again and publishes it and the stories whether or not they changed.
