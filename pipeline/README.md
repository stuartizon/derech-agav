# Pipeline

The pipeline, in Python, to build the various data used by the app. Parts of this run in CI, others only ad hoc/by hand. It can all be run locally while developing.

### Contents
- [Inputs](#inputs) - the raw data sources consumed by the pipeline
- [Outputs](#outputs) - the outputs from the pipeline
- [Structure](#structure) - the structure of the repository
- [Commands](#commands) - CLI commands
- [Manual steps](#manual-steps) - flows for updating the street register, guide, translating and recording the story entries
- [Monthly refresh](#monthly-refresh) - monthly flow for updating OSM and updating the street index

## Inputs

There are several raw data sources that we consume:

| Source | What it gives us | Data velocity | Kept in |
| --- | --- | --- | --- |
| Mapping data from the [OpenStreetMap extract for Israel](https://download.geofabrik.de/asia/israel-and-palestine.html) | The offline map, and the street shapes the app works out your street from | Assumed to change daily | Cloudflare R2, as it's too large to commit. Referenced in `data/raw/osm.properties` |
| The Israeli government [street register](https://data.gov.il/he/datasets/population_authority/israel-streets-synom) | Official street codes, which become our permanent street IDs | Infrequently | Parsed into `data/raw/street-register.json` |
| The Tel Aviv-Yafo Municipality's [street guide](https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו) on Hebrew Wikisource and attached PDFs | The text the stories start from, one entry per street namesake | Infrequently | Parsed into `data/raw/street-guide.json` |

## Outputs

Here are the main outputs our pipeline produces, as required by the phone app.

| Name | Description |
| --- | --- |
| `tel-aviv.pmtiles` | The offline vector map. Built from the OpenStreetMap extract, used to display the map of Tel Aviv to the user. |
| `street-shapes.geojson` | A list of geometric coordinates for every street, also built from the OpenStreetMap extract, used to accurately detect which street a user is walking along. |
| `style.json` | The styles, colors, fonts etc. used to render the map on the user's device. |
| `stories.json` | A complete list of stories, with descriptions in English, the street ids each one relates to, and links to audio recordings and images for each. |
| `manifest.json` | The complete manifest of latest resources (the pmtiles, geojson, stories etc.) This is the only file that can update in place. All the others include unique hashes in their filenames.|

These outputs are all hosted on Cloudflare R2, along with the various recordings and images for each story.

## Intermediate datasets

### The street index
We need to join several raw sources in order to create it, but we commit it to the repo so that we can track changes on it, and it's used as an input to several other steps.

This is the file `data/lookup/street-index.json` with one row for each street, created by matching the street names from OSM to the names in the street register, as well as the entries in the guide. Each street is listed here uniquely, with its relevant guide entry and preferred English spelling.


Having this committed to the repo ensures that builds match and name streets the same way every time, and we can easily identify when streets are added or renamed in our raw sources. This is discussed in more detail below.

The matching only drafts a row, the first time a street appears. After that the row is ours: about half the rows have an ID, story or English name fixed by hand or with Claude, and nothing regenerates them. So treat the file as a curated list that a command adds draft rows to, not as an output you can rebuild.

## Structure
```
└── pipeline
    ├── checks                         # Tests run on the real built files, one folder each
    │   ├── map                        # the built map
    │   ├── street_guide               # the parsed guide
    │   └── street_shapes              # the built street shapes
    ├── data
    │   ├── lookup                     # Lists we keep by hand, or by asking Claude: the street index, the word pointing dictionary
    │   ├── processed                  # Processed datasets: translated street guide, recordings, pictures
    │   └── raw                        # Raw datasets: street guide, street register, pictures not on Commons, and the pin to the OSM extract on R2
    ├── src
    │   └── derech_agav_pipeline       # The pipeline's code, one package per step
    │       ├── map                    # build-map: sea, city edge, English street names, Planetiler, map style
    │       ├── pictures               # find-pictures and review-pictures
    │       ├── recordings             # record-stories and review-recordings
    │       ├── stories                # build-stories and build-manifest
    │       ├── street_guide           # fetch-street-guide and translate-street-guide
    │       ├── street_index           # build-street-index: IDs, guide entries and English names
    │       ├── street_register        # fetch-street-register
    │       └── street_shapes          # build-street-shapes
    ├── tests                          # Unit tests on small hand-made data, a folder for each package
    ├── docker-compose.yml             # The pipeline and Planetiler containers
    ├── Dockerfile                     # The Python environment
    └── go                             # Shortcuts for every pipeline command

```

## Commands

| Command |  What it does |
| --- | --- | 
| `./go build-street-index` | Updates the street index to identify new/renamed streets |
| `./go fetch-street-guide` | Fetches and parses the municipality street guide |
| `./go fetch-street-register` | Fetches and parses the official street register |
| `./go record-stories` | Records audio files for each guide entry using Gemini TTS |
| `./go translate-street-guide` | Translates the guide entries into English |

## Manual steps

These steps are manual because the data doesn't change very frequently, the steps are expensive to rerun, or they require some level of human oversight to validate:

### Fetching the street register
The register is published on data.gov.il and changes only when streets are named/renamed. It's committed into the raw folder in the repo.

```mermaid
flowchart LR
  datagov[(Street register on data.gov.il)]
  fetchRegister[[fetch-street-register]]
  register(data/raw/street-register.json)

  datagov --> fetchRegister --> register
  
  classDef process fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
  classDef file fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
  class fetchRegister process
  class register file
```

### Fetching and translating the street guide
The guide is a 2005 book, with a few streets named each year since then. The parsed text is committed to the repo and can be reviewed in a pull request.

Afterwards we translate the guide's entries into English using Claude, into `data/processed/street-guide.en.json`. This translation reads the street index for its English street names, so that the stories and streets spell the names consistently with each other. As this uses Claude under the hood and each run costs money, it's run by hand, not in the CI. The result is committed back to the repo and can be reviewed in a pull request. 

In the output file we keep a hash of the Hebrew text, prompt and model, so if the data is the same or if a run interrupts halfway, a restart skips the previous entries. An entry is only translated again when its Hebrew text, the prompt or the model changes.

```mermaid
flowchart LR
  wikisource[(Street guide on Wikisource)]
  fetchGuide[[fetch-street-guide]]
  translate[[translate-street-guide]]
  guide(data/raw/street-guide.json)
  english(data/processed/street-guide.en.json)
  index(data/lookup/street-index.json)

  wikisource --> fetchGuide --> guide --> translate --> english
  index --> translate

  classDef process fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
  classDef file fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
  class fetchGuide,translate process
  class guide,english,index file
```

### Recording the guide entries
The stories (in English) are recorded with Gemini TTS's Sadaltager voice. However, these guide entries are filled with Hebrew (transliterated) words and names and places from other languages. It turns out that Gemini pronounces these best when they are written in Hebrew characters. To assist with the pronunciation, we maintain a word pointing dictionary `data/lookup/word-pointing.json`. While this might seem like a backwards step, after we've translated these words from Hebrew to English, it's only for the purpose of making the recording - the text will appear still in English on the user's phone screen.

After matching with the word pointing list, each story is recorded with gemini-3.8-flash-tts. The recording is rechecked to see if there are any words read differently to how they were intended, and can be retaken up to 4 times. As this is also a potentially expensive step to run, it is done by hand, not in the CI.

In the output file we keep a hash of the text, model, voice and style, so a story is only rerecorded when one of these values changes.


```mermaid
flowchart LR
  english(data/processed/street-guide.en.json)
  wordPointing(data/lookup/word-pointing.json)
  recordStories[[record-stories]]
  recordings(data/processed/recordings.json)
  audio@{ shape: st-rect, label: "app/audio/#lt;sha256#gt;.mp3" }
  english & wordPointing --> recordStories --> recordings & audio

  classDef process fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
  classDef file fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
  classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A

  class recordStories process
  class english,wordPointing,recordings file
  class audio r2
```

### Finding the images
Each story shows a picture of who or what it's about, taken from Wikimedia Commons. Every image must be on Commons, so if we want one that isn't, we upload it there first. We only allow images which are public domain, CC0, CC BY or CC BY-SA.

The chosen images are listed in `data/processed/images.json`, one entry per story that has a picture: the story's English name, the Commons file, and optionally the part of it to crop to. Stories with no picture are left out. This file is edited by hand, or by asking Claude to change it, and every entry is checked in a pull request.

`find-images` adds entries for stories that aren't in the file yet. It searches Wikidata (the database behind Wikipedia) by the story's English and Hebrew names, ignoring titles, uses Claude to check it's the right entry from the story's text, and takes that entry's Commons image. Claude isn't entirely reliable here, which is why every choice is checked. It costs money, so it's run by hand. Stories it finds nothing for are asked about again on the next run.

The images themselves are built from this file in the main CI (see [Main CI](#main-ci)).

```mermaid
flowchart LR
  english(data/processed/street-guide.en.json)
  findImages[[find-images]]
  choices(data/processed/images.json)

  english --> findImages --> choices

  classDef process fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
  classDef file fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A

  class findImages process
  class english,choices file
```

## Monthly refresh
On the first day of each month, we refresh the OSM data. OSM is assumed to change fairly frequently, so this process allows us to pick up the latest edits, rebuilding the map and the street shapes. This process is also how new streets get added to the street index, so it's worth running by hand to pick up new streets, for example after a street is named.

Because [Geofabrik](https://download.geofabrik.de/asia/israel-and-palestine.html) only keeps the latest extract of the raw OSM data, the first thing we do in this pipeline is fetch the raw data and upload it to our R2 bucket, with a unique hash. We pin the new version in `data/raw/osm.properties`. Then we update the street index, using the OSM data, the street register and guide. (This process is explained in more detail [here](#the-street-index)).

If there are changes, they are committed back to the repo, and this process opens a pull request (which triggers the main CI build on merge).

```mermaid
flowchart TD
  osm[(OpenStreetMap, from Geofabrik)]
  keep[[Upload to R2]]
  r2osm@{ shape: rect, label: "raw/osm/#lt;sha256#gt;.osm.pbf" }
  register(data/raw/street-register.json)
  guide(data/raw/street-guide.json)
  buildIndex[[build-street-index]]
  streetIndex(data/lookup/street-index.json)

  osm --> keep --> r2osm --> buildIndex
  register & guide --> buildIndex
  buildIndex --> streetIndex

  classDef process fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
  classDef file fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
  classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A

  class keep,buildIndex process
  class r2osm r2
  class register,guide,streetIndex file
```

## Main CI
On commit to main, the CI joins the OSM data (from the pinned extract) to the street index, to produce the vector map and the street shapes json. This only runs when the pin, the street index or the map code changes.

`build-images` needs no Claude, since everything it needs is in `data/processed/images.json` (see [Finding the images](#finding-the-images)). Each image is named on R2 by a hash of what it's made from: the Commons file, the crop and a version number for the crop code, as `app/images/<sha256>.webp`. So build-images can work out every image's name from the file, and only downloads and crops the ones not yet on R2. It also fetches each image's credit from Commons for the stories file. Then `build-stories` joins the English translation, the recordings, the images and the street index into the stories file. The audio is already on R2, uploaded by the workflow that recorded it.

Once the map outputs and the stories file have been uploaded to R2, along with the map style, `build-manifest` checks every recording the stories list is on R2, then updates the manifest file to point to them and uploads that. This runs when the stories, the map or its style change.

```mermaid
---
config:
  layout: layered
  layered:
    edgeRouting: straight
    lineHops: false
---
flowchart TD
  r2osm@{ shape: rect, label: "raw/osm/#lt;sha256#gt;.osm.pbf" }
  streetIndex(data/lookup/street-index.json)
  buildMap[[build-map]]
  buildShapes[[build-street-shapes]]
  tiles@{ shape: rect, label: "app/map/#lt;sha256#gt;.pmtiles" }
  shapes@{ shape: rect, label: "app/street-shapes/#lt;sha256#gt;.geojson" }
  english(data/processed/street-guide.en.json)
  recordings(data/processed/recordings.json)
  choices(data/processed/images.json)
  buildImages[[build-images]]
  images@{ shape: st-rect, label: "app/images/#lt;sha256#gt;.webp" }
  buildStories[[build-stories]]
  stories@{ shape: rect, label: "app/stories/#lt;sha256#gt;.json" }
  mapStyle(src/derech_agav_pipeline/map/style.json)
  buildManifest[[build-manifest]]
  manifest@{ shape: rect, label: "app/manifest/v2.json" }
  r2osm & streetIndex --> buildMap & buildShapes
  buildMap --> tiles
  buildShapes --> shapes
  choices --> buildImages --> images
  english & recordings & images & streetIndex --> buildStories --> stories
  tiles & shapes & stories & mapStyle --> buildManifest --> manifest

  classDef process fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
  classDef file fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
  classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A

  class buildMap,buildShapes,buildImages,buildStories,buildManifest process
  class r2osm,tiles,shapes,images,stories,manifest r2
  class streetIndex,english,recordings,choices,mapStyle file
```


## asdasdfasdfasdfasdfasdfasdfasf

`data/raw/` holds only copies of outside data, written by the fetch commands and the refresh workflow, or a pin to one. Don't edit them by hand; fetch them again.

`data/processed/` holds what our code makes from the sources, with fixes made by hand that later runs keep:

- `street-guide.en.json`: the guide's English translation (see [Translating it](#translating-it)).
- `pointed-names.json`: the Hebrew names the stories are recorded with (see [Pointed names](#pointed-names)).
- `recordings.json`: the stories recorded so far, each with its MP3's URL on R2 (see [Recording the stories](#recording-the-stories)).
- `pictures.json`: each story's Wikidata entry and picture, with the picture's URL on R2 and its credit (see [Finding the pictures](#finding-the-pictures)).
- `street-index.json`: one row for each street, with its permanent ID (see [Street IDs](#street-ids)), the guide entry that tells its story (see [Matching it to the streets](#matching-it-to-the-streets)), each with how it was matched, and its English name (see [English names](#english-names)). The refresh workflow adds rows for new streets, for a person to check (see [Checking new streets](#checking-new-streets)).

The map, the street shapes and the stories file aren't committed. CI builds the map and street shapes from the pinned extract and uploads them to Cloudflare R2, and the manifest points the app to them (see [The map](#the-map)). CI builds the stories file from the translation, the recordings, the pictures and the street index, and publishes it to R2, where the app downloads it (see [The stories file](#the-stories-file)).

## How the steps fit together

Steps are grey, and each is a `./go` command, apart from uploading to R2. Arrows join steps to the files they read and write. Files are blue when they're committed to the repo, and pink when they're on Cloudflare R2. A step that writes to R2 builds the file locally first, and CI uploads it.

### On a merge to main

This runs in CI on a merge to `main`. The map and street shapes are built when the map or street shapes code, `data/lookup/street-index.json` or the pin change. It builds from the pinned extract, so the same commit always gives the same map and street shapes, and both come from the same OpenStreetMap data. `build-street-shapes` only reads `data/lookup/street-index.json`, and gives each street the ID in its row. A street with no row fails the build. `build-map` reads it too, to label each street with its English name. Since the extract is pinned, new streets only come with a refresh, which adds their rows (see below), or a change to which streets the build takes.

Then the manifest is written when the stories, the map or its style change: `build-stories` builds the stories file, and once `build-manifest` has checked that every recording it lists is on R2, CI uploads it and the style, and then the manifest that points to them and to the map (see [Publishing the stories and the map](#publishing-the-stories-and-the-map)).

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

    r2osm@{ shape: rect, label: "raw/osm/#lt;sha256#gt;.osm.pbf" }
    streetIndex("data/lookup/street-index.json")
    english("data/processed/street-guide.en.json")
    recordings("data/processed/recordings.json")
    mapStyle("src/derech_agav_pipeline/map/style.json")
    tiles@{ shape: rect, label: "app/map/#lt;sha256#gt;.pmtiles" }
    shapes@{ shape: rect, label: "app/street-shapes/#lt;sha256#gt;.geojson" }
    audio@{ shape: st-rect, label: "app/audio/#lt;sha256#gt;.mp3" }
    stories@{ shape: rect, label: "app/stories/#lt;sha256#gt;.json" }
    manifest@{ shape: rect, label: "app/manifest/v2.json" }
    r2osm --> buildMap & buildShapes
    streetIndex --> buildMap & buildShapes
    buildMap --> tiles
    buildShapes --> shapes
    english & recordings & streetIndex --> buildStories --> stories
    stories & audio & mapStyle & tiles & shapes --> buildManifest --> manifest

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    class buildMap,buildShapes,buildStories,buildManifest step
    class r2osm,tiles,shapes,audio,stories,manifest r2
    class streetIndex,english,recordings,mapStyle repo
```

### Refreshing the OpenStreetMap data

This runs in CI on the first of each month, or by hand. It's the only way new OpenStreetMap data comes in. It builds the map and street shapes from the new extract to check them, with `build-street-shapes --add-new-streets`, which adds a row to `data/lookup/street-index.json` for each new street, from the register and the guide. Then it opens a pull request that changes the pin, with those rows to check, and says whether the checks passed. Merging that pull request runs the build above.

```mermaid
flowchart TD
    osm[("OpenStreetMap,<br>from Geofabrik")]

    keep["Upload to R2"]
    buildMap["build-map,<br>to check it"]
    buildShapes["build-street-shapes<br>--add-new-streets"]

    r2osm@{ shape: rect, label: "raw/osm/#lt;sha256#gt;.osm.pbf" }
    register("data/raw/street-register.json")
    guide("data/raw/street-guide.json")
    streetIndex("data/lookup/street-index.json,<br>with rows for new streets")

    osm --> keep --> r2osm --> buildMap & buildShapes
    register & guide --> buildShapes
    buildShapes --> streetIndex

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    class keep,buildMap,buildShapes step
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

    classDef step fill:#E8E8E8,stroke:#6B6B6B,color:#1E2A3A
    classDef r2 fill:#F8BBD7,stroke:#E0408A,color:#1E2A3A
    classDef repo fill:#7FB8E6,stroke:#1D5FA8,color:#1E2A3A
    class fetchRegister,fetchGuide,translate step
    class register,guide,english,index repo
```

The translation reads the street index for its English street names, so the stories spell names the way the streets do (see [Translating it](#translating-it)). The street index never reads the translation.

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
| `find-pictures` | By hand, from the **Find pictures** workflow in the Actions tab | Claude's answers cost money, each picture is checked before it ships, and Wikimedia limits shared cloud addresses |
| `build-stories`, `build-manifest` | In CI's **publish-manifest** job, after publish-map, on a merge to `main` that changes the translation, the recordings, the pictures, the street index, the map, the style or their code, or when started by hand from the Actions tab on `main` | The app downloads the stories and the map, so they're published from `main` only, after review, and reach installed apps without a new release |

They're all in one Python project because they share code, and the street shapes build uses the register and the guide.

### Checking new streets

A street with no row in `data/lookup/street-index.json`, because it's new in OpenStreetMap or was renamed there, gets one when the street shapes are built with `--add-new-streets`, as the refresh workflow does. Without it, the build fails until the street has a row. Where its name is the same as a name in the register, or as an entry in the guide, that part says `"same name"`. Otherwise it says `"similar name"`, `"own"` for an ID of our own, or `"none"` for no story found. Its English name is OpenStreetMap's. Each row also has `checked`, which is `true` only when both parts are `"same name"` and it has an English name (or is a numbered street), and `false` for a person to check. The street shapes checks fail while any street's row has `"checked": false`, and so does `./go check`, so nothing unchecked is published.

The refresh workflow's pull request brings in the new rows, and says how many need checking. On its branch, for each row with `"checked": false`, fix the `id` and `register_name` (see [Street IDs](#street-ids)) or the `guide_entry` (see [Matching it to the streets](#matching-it-to-the-streets)) if they're wrong, setting that part's `_matched_by` to `"by hand"`, check the `name_en` against the rules in [English names](#english-names), and set `checked` to `true`. Pushing that runs CI on the pull request. If the street is new in the register too, run `./go fetch-street-register` on your own computer first.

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

`./go build-map` runs five steps, each in its own container: `build-sea` (Python) builds the sea from the coastline, `build-city-edge` (Python) builds the land outside Tel Aviv-Yafo and the city limit from its municipal boundary, so the style can set the city apart from its neighbours, `name-streets` (Python) copies the extract with each street's English name from `data/lookup/street-index.json` in place of OpenStreetMap's `name:en`, so the map labels streets with the same names as the app (see [English names](#english-names)), Planetiler builds the tiles from that copy with the schema in `src/derech_agav_pipeline/map/planetiler.yml`, which also sets the map's bounds and zooms, and `check-map` (Python) checks the result. They share files through the mounted repo. Then the tests in `checks/map/` check the real map: that real streets have our English names, the sea and beaches are where they should be, Ramat Gan is outside the city, and it fits the 20 MB size budget. To upgrade Planetiler, change its image version and digest in `docker-compose.yml`.

The map isn't committed to the repo ([ADR 0004](../docs/adr/0004-maplibre-with-offline-openstreetmap-tiles.md)). The **publish-map** job of the Pipeline workflow builds it from the pinned extract, checks it and uploads it to Cloudflare R2 ([ADR 0028](../docs/adr/0028-keep-map-files-on-r2-by-content-hash.md)). Each file is stored under its own SHA-256, such as `app/map/<sha256>.pmtiles`, under `app/` with everything else the app downloads, so a URL always gives the same bytes. It runs when a change to the map build or the pinned extract merges to `main`, or when you run the Pipeline workflow by hand from the Actions tab, on any branch. On `main`, the publish-manifest job then points the manifest's `map` entry to it (see [Publishing the stories and the map](#publishing-the-stories-and-the-map)). A map built on a branch is uploaded, and its summary gives its hash, but the manifest never points to it.

### The OpenStreetMap extract

Every build uses the extract that `data/raw/osm.properties` pins, by URL and SHA-256 ([ADR 0029](../docs/adr/0029-build-the-map-from-a-pinned-openstreetmap-extract.md)), so a build of the same commit always gives the same map and street shapes, wherever it runs. `./go download-osm` downloads it and checks it. Geofabrik only keeps today's extract, so the pinned ones are kept on R2, as `raw/osm/<sha256>.osm.pbf`.

The **Refresh OpenStreetMap data** workflow brings in new data. It runs on the first of each month, or by hand from the Actions tab. It downloads today's extract from Geofabrik (`./go download-latest-osm`), uploads it to R2, builds the map and street shapes from it to check them, and opens a pull request that changes the pin, saying whether the checks passed. If the extract hasn't changed, it does nothing. See [Checking new streets](#checking-new-streets) for what to do with the pull request.

## The street shapes

`build-street-shapes` builds `street-shapes.geojson`, the street shapes the app matches your location against to work out which street you're on ([ADR 0005](../docs/adr/0005-detect-the-current-street-on-the-phone.md)), from the same extract as the map. The map's tiles are too simplified for that ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md)).

```sh
./go download-osm        # if you haven't already
./go build-street-shapes # writes pipeline/out/street-shapes.geojson and checks it
./go build-street-shapes --add-new-streets  # also adds rows to data/lookup/street-index.json for new streets
```

Each feature is one street: all the OpenStreetMap ways with the same Hebrew `name`, counting the Hebrew geresh and gershayim (׳ ״) as a plain apostrophe and quote mark, since OpenStreetMap spells some streets both ways, joined into a `MultiLineString`, with its permanent `id` (see [Street IDs](#street-ids)), `name`, `name_en` (its English name from its row in the street index, or `null`; see [English names](#english-names)) and `osm_way_ids` properties. It has only walkable highways, so no motorways or trunk roads, and no service roads with names that describe them, like the Central Bus Station's ramps ("Floor 2") and car park entrances, and only streets inside Tel Aviv-Yafo's municipal boundary from OpenStreetMap; a way that crosses the city line is kept whole. The code is in `src/derech_agav_pipeline/street_shapes/`, and the tests in `checks/street_shapes/` check the real file: that well-known streets are there with English names, that the neighbouring towns aren't, that every street's row is checked, and that it fits a 5 MB budget.

The publish-map job uploads `street-shapes.geojson` to R2 with the map, and the manifest's `map` entry names it with the map.

The file isn't committed. The **publish-map** job builds and checks it too, and uploads it with the map. Neighbourhoods come later.

## Street IDs

The app saves the streets you've walked by ID, so each street has an ID that never changes ([ADR 0016](../docs/adr/0016-publish-content-as-versioned-json.md), [ADR 0027](../docs/adr/0027-street-ids-from-the-national-street-register.md)). OpenStreetMap has no ID for a street, only for its ways, which are split and merged all the time. So a street's ID is its code in the national street register, which the Population and Immigration Authority publishes [on data.gov.il](https://data.gov.il/he/datasets/population_authority/israel-streets-synom), with other names for each street, such as old spellings, and the number a street had before it was named.

`fetch-street-register` saves Tel Aviv-Yafo's rows of the register to `data/raw/street-register.json`, sorted by code. Each row is a `code`, the street's `official_code`, and a `name`: the row whose code is the official code has the official name, and the others are other names for it. The register changes when streets are named, so run this by hand now and then, and commit the result. data.gov.il turns away some cloud machines, so run it on your own computer:

```sh
./go fetch-street-register  # rewrites pipeline/data/raw/street-register.json
```

`build-street-shapes --add-new-streets` gives every street that has no row in `data/lookup/street-index.json` an ID, in a new row, keeping the rows already there. Each row is a `street` (the Hebrew name in OpenStreetMap), its `id`, the official name for its code in `register_name`, or `null`, and how it was matched in `id_matched_by`, followed by its story (see [Matching it to the streets](#matching-it-to-the-streets)). The ID is matched like this:

1. `"same name"`: the street's name is an official or other name in the register.
2. `"similar name"`: the names are the same once Hebrew points, punctuation, word order, titles like "הרב", and ו and י are set aside, and then street types like "סמטת" too, as long as only one code fits.
3. `"own"`: anything else, like bridges, most squares and newly named streets, gets an ID of our own, from 100000 up, so it can't clash with a code.

A new row is checked automatically only when its ID and its story both matched by `"same name"` (see [Checking new streets](#checking-new-streets)). A row fixed by hand says `"by hand"`.

Streets that share a code share the ID only if they touch, or nearly (within 100 m, since pieces of one street in OpenStreetMap often stop short of each other), so that they're really one street in pieces, like ז'בוטינסקי and שביל ז'בוטינסקי. Separate places with one name get their own IDs, since walking one shouldn't color in the other: the place with a street whose name is in the register keeps the code. To fix a row, change its `id` or `register_name` and set `id_matched_by` to `"by hand"`. Rows are never changed or removed once published, even if the street leaves OpenStreetMap, so an ID never changes meaning. A renamed street gets a new row, which usually finds the same code through the register's other names.

## English names

Each row of `data/lookup/street-index.json` has the street's English name in `name_en`, which the app shows and says and the map labels the street with, and `name_en_from`, which says where it came from: `"OpenStreetMap"`, `"by hand"`, or `"none"` ([ADR 0030](../docs/adr/0030-our-own-english-street-names.md)). A new row takes the commonest `name:en` of its ways in OpenStreetMap. OpenStreetMap's English names have typos, names written surname first and the odd wrong person, and the city's own English names are in capitals and surname first, so a person checks each one, and changes it by hand where it breaks these rules:

- A street is just its name, as people say it: Dizengoff, not Dizengoff Street.
- Other kinds of street say what they are, in English, after the name: Rothschild Boulevard (שדרות), Habima Square (כיכר), Namir Road (דרך), Antebi Alley (סמטת), Reading Path (שביל, משעול), Wauchope Bridge, Carlebach Tunnel, Ayalon Promenade (טיילת) and Cinematheque Plaza (רחבת).
- People are given name first. OpenStreetMap's spelling stays unless it misspells how a well-known person wrote their own name: Shimon Avidan, Oskar Schindler, Yigal Allon, Elisabeth Bergner, Schnitzler. A Russian -ov stays -ov (Sokolov, not Sokolow), and a famous street keeps its usual spelling (Shenkin, Levinsky).
- Titles in the Hebrew name are kept, in English: Dr., Prof., Rabbi (for הרב and רבי), Judge and General. Talmudic sages keep Rav, Rabban and Rabbenu.
- Everything else stays in Hebrew, written as OpenStreetMap mostly writes it, with ה as Ha joined to the next word: HaYarkon, HaHagana Road, Shaul HaMelech, Haggai HaNavi, Binyamin MiTudela. English is used only where people already know the English name: King George, Jaffa, Tiberias, Plato, Aristotle. The story can explain a Hebrew name. Where א or ע splits a doubled vowel, an apostrophe goes between them (Ya'akov, Ze'ev, Be'er Sheva, HaMa'apilim), so English readers don't read one long vowel; other vowel pairs run together (Noam). The sound in "shy" is written ai (Shai), and the sound in "way" is written ei (Hei, Meitav), as are construct endings (Chachmei, Chasidei). Zion and Israel in a Hebrew phrase are Tzion and Yisrael (Chovevei Tzion, Am Yisrael Chai), but a city, a school or a person keeps its own spelling (Rishon LeZion, Mikve Israel, Israel Galili). צ is written Tz (HaChalutzim), and both כ and ח are written Ch (HaMelech, Chaim), unless a name has a set English spelling (Bar Kokhba, Smuts, Noah, Hebron, Yitzhak), is the usual English name of a place in Israel (Hadera, Tel Hai, Nahal Oz), is Arabic (Naguib Mahfouz), or is how a well-known person wrote their own name (Hannah Szenes, Nahum Gutman).
- A numbered street has no English name, since its number is the same in English.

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

- `name`: who or what the entry is about, as the guide writes it, usually "surname, first name". The guide isn't consistent: the א page puts first names first, and ב and ג leave out the comma.
- `other_names`: anything in brackets, such as a birth name, and `street_type`: the kind of street when the heading says, such as סמטה or שדרות.
- `born` and `died`: the years in the heading, or `null`. A heading that gives a century instead, as in "המאה ה־17", has neither, and the century is left out of the name.
- `see`: for a heading that only points to another entry ("– ראו"), the entry it points to. Pointers have no text. An alley or square with no text of its own, like "שמעון בר יוחאי [סמטה]", points to the street it's named with, and an entry whose only text is "ראו לעיל" (see above) points to the entry before it, and so does an entry whose only text is "ראו X". The PDF copy lost the heading markup of some pointers, leaving them as lines like "בחור אליהו – ראו אליהו בחור" inside the entry before, so those lines are split out as pointers, and any text after one is the entry whose heading was lost. Empty copies of a heading are left out.
- `text`: the entry as plain Hebrew paragraphs, without wiki markup. The printed guide's asterisks, which mark a word with an entry of its own, are left out.
- `letter` and `revision`: the page and revision it came from.

The entries for the streets named since 2005 come after the book's, from the PDF, which the municipality links from its [street guide page](https://www.tel-aviv.gov.il/Visitors/KnowTelAviv/Pages/streets.aspx) with the same terms and credit as the book. The file's `since_2005` says where it is. They have the same fields, with `revision` `null`, `letter` the first letter of the name, and no pointers. The PDF writes names "surname first name", with a title after a comma, as in "ניסים יצחק, רב". An entry with the same name as one in the book, such as Lili Menachem, updates the book's entry where it stands, since the PDF is newer: it keeps the book's name and letter, so the streets that tell it still find it, and takes the PDF's text and years, with `revision` `null`. `src/derech_agav_pipeline/street_guide/since_2005.py` reads the PDF's text with Poppler's `pdftotext`, which is in the pipeline's Docker image, and splits it into entries: each entry is a paragraph that starts with a heading, the name, other names in brackets and years, then a dash. A paragraph that doesn't start with a heading carries on the entry before, as when an entry runs onto the next page. Like the PDF copy of the book's later letters, `pdftotext` moves numbers and the punctuation round them about, as in "( – )2003-1919" for "(1919-2003) –" and "ב .1906-" for "ב-1906.", so the parser puts them back.

Letters נ to ת were pasted into Wikisource from the PDF without tidying, so the parser strips their hidden direction marks, copes with jumbled brackets and commas, and moves spaces and punctuation back to the right side of numbers, as in "ב־ ,1954לא" for "ב־1954, לא". On every page it puts ranges of years low to high, which the guide writes high to low, and drops the asides Wikisource's editors added that link to Wikipedia. Wikisource's footnotes are left out, but a few photo captions in the guide come through as entries. `./go fetch-street-guide` then runs the tests in `checks/street_guide/` on the new file: about 1,900 entries from the book and 170 from the PDF, each with a name and text, no markup left, tidy punctuation, and some well-known entries. It isn't published to the app. Matching entries to streets comes next (see [Matching it to the streets](#matching-it-to-the-streets)).

### Translating it

`translate-street-guide` translates the guide's entries into English with Claude, into `data/processed/street-guide.en.json` ([ADR 0023](../docs/adr/0023-translate-the-street-guide-with-claude.md)). Each run costs money, so it's run by hand, not in CI, and the result is committed and reviewed in a pull request. It needs an Anthropic API key in `ANTHROPIC_API_KEY`:

```sh
export ANTHROPIC_API_KEY=...
./go translate-street-guide 'לסל, פרדיננד' 'נורדאו, מקס, ד"ר'  # only these entries, by Hebrew name
./go translate-street-guide                                    # every entry not yet translated
```

To run it without your own computer, start the **Translate street guide** workflow from the Actions tab on your branch. It uses the `ANTHROPIC_API_KEY` repository secret and commits the result back to the branch, even if the run fails partway.

Each English entry has the `letter` and Hebrew name (`he_name`) of the entry it translates, its English `name` and `text`, and an `input_hash` of the Hebrew, the prompt and the model. A run skips entries whose hash is already in the file, so after a parser fix or a Wikisource edit it only translates the entries that changed, and it drops translations of entries that are gone. Changing the prompt or the model in `src/derech_agav_pipeline/street_guide/translate.py` changes every hash, so the next run translates everything again. Pointers to other entries have no text and aren't translated.

The same run then respells names in the English to follow the streets' English names in the [street index](#english-names), so the story of the street called Aviasaf isn't about "Abiasaph". For each entry it tells Claude the English names of the streets named after it, and of the other streets whose Hebrew name, or whose namesake's surname, appears in the Hebrew text. Claude answers with only the names to respell, such as "Abiasaph" to "Aviasaf", and the code makes those changes to every whole word in the entry's `name` and `text`. Only people's names are respelled, and only their spelling: places, groups and words such as "Haganah" and "Beersheba" stay as the translation has them, and so do other forms of a name, such as "King Saul" and "Avicenna", even though their streets are HaHagana, Be'er Sheva, Shaul HaMelech and Ibn Sina. It asks about eight entries at once, prints every change as it makes it, to check in the pull request, and saves after each entry, so a stopped run carries on where it left off. Each respelled entry has a `spellings_hash` of the street names it followed, the respelling prompt and the model, so a run only respells again the entries whose streets have been renamed, or that were translated again. The prompt is in `src/derech_agav_pipeline/street_guide/respell.py`. Last, without Claude, each story's title takes its street's spelling where they're the same words spelled another way, such as Zikhron Ya'akov for the street Zichron Ya'akov, and so does the text wherever it has the title. A respelled title of more than one word changes in every other story too, so the stories that mention Hovevei Zion say Chovevei Tzion, like its street. A one-word name, such as Joel, can be someone else, so it doesn't spread, unless it's a Hebrew name starting with Ha (HaTechiya). A translated title (Hyssop for the street Ezov), another form of a person's name (Max Bodenheimer for Dr. Bodenheimer), or a word the street gives Ha to (Shofar for HaShofar) stays.

Then the run writes the sentence or two each story opens with, which say which street you're on and who or what it's named after, and reads on into the story: "Ezov is Hebrew for hyssop, a strongly scented plant." The app shows and says it in place of the start of the text, which often begins with a fragment such as "Poet, writer and translator." For each story told on a street, Claude gets its English title and text, the English names of all its streets, and one of a few shapes to begin with ("Bialik Street is named for...", "Bialik Street remembers..."), picked from the story's name, since stories written one at a time otherwise all begin alike, and answers with an `opening` and `replaces`, the exact start of the text the opening takes the place of, or nothing. A story told on more than one street, such as Shabazi and Shabazi Alley, names them all, so one recording works on any of them. Claude takes in a fragment or short sentence, keeping its words, in the first sentence or as a second one ("He was a poet, writer and translator."), and otherwise just names the street and who or what it's named for, and leads into the text as it is. An opening is left out, and printed, if the text doesn't start with what it replaces, if it ends a sentence where the text goes on with the same one, if it replaces nothing and says five words in a row that the text right after it says again, or three of the facts its first sentence gives (words other than the story's title, its streets and words like "named" and "Hebrew"), so "Balfour Street is named for Lord Balfour, Prime Minister of Britain from 1902 to 1905" can't come before "Prime Minister of Britain (1902–1905)...", if it drops any word that matters from what it replaces (small words like "and" and "the" aside), so the story never loses a fact, if it doesn't name each street (give or take a kind of street, so "Nordau Boulevard and its alley" will do), if it's longer than 40 words, or if it has an em dash or interpunct. The opening sits beside the text rather than in it, so translating or respelling the text again doesn't lose it, and each has an `opening_hash` of the story's English and its streets, so a run only writes again the openings whose story or streets have changed, or that no longer pass the checks. A new prompt or model doesn't write every opening again, since that costs money: to have a run write some again, delete their `opening_hash`. The prompt is in `src/derech_agav_pipeline/street_guide/opening.py`.

Last, it drafts pointed Hebrew for the names in each story, for the recordings (see [Pointed names](#pointed-names)).

### Pointed names

The stories are to be recorded with Gemini's Sadaltager voice ([ADR 0024](../docs/adr/0024-narrate-with-gemini-tts-names-in-pointed-hebrew.md)). An English voice reads "Rachel" as the English name and guesses at "Shabazi", so the text it reads has Hebrew names and places written in Hebrew letters with vowel points, inside the English sentence: "רָחֵל Street is named for a poet...". The points stop the voice guessing between sounds such as b and v.

`data/processed/pointed-names.json` is the one list of them, from the English form in the stories to its pointed Hebrew, so each name is said the same way in every story and checked once. Review it in pull requests like story text. `spoken_text()` in `src/derech_agav_pipeline/street_guide/spoken.py` builds the text a story is recorded from: its opening in place of the start of the text it replaces, as the app shows it, with every name on the list in pointed Hebrew, longest first, as whole words, and not inside a longer name joined by a hyphen or apostrophe, as "Ben" is in "Ben-Gurion" (a possessive's "'s" can follow). Matching is case sensitive, so "Him", for the army corps, isn't "him", and a name written two ways, such as "Midrash" and "midrash", has an entry for each. The text shown in the app keeps the English names.

What goes on the list:

- Hebrew names of people and places, as Israelis say them: Ya'akov, Kinneret, Neve Tzedek, Tel Aviv, and foreign surnames Israelis say their own way, such as Dizengoff and Lilienblum.
- Not familiar English forms of names: Jerusalem, Jaffa, Tiberias, Jacob, Joseph, Moses, Aaron, Abraham, Joshua, Judah, Gideon, Daniel, David and Zion stay English. Modern Israelis keep their Hebrew first names, so the list has full names such as David Ben-Gurion, and Hebrew phrases stay whole, such as Magen David Adom and Hovevei Zion, as the text has them. Less familiar biblical names and places are said in Hebrew, such as Nehemiah, Zebulun, Safed and Shechem, and so are places that sound much the same in both, such as Hebron.
- Names the text puts after "the" are pointed without the Hebrew article הַ, so "the Haganah" is not said "the HaHaganah": Haganah, Histadrut, Technion, the Netziv.
- Write ג׳, ז׳ and צ׳ with the geresh mark (׳) right after the letter, before its vowel, as in סֶג׳ֶרָה: with an apostrophe the voice said Sejera as "Segera".
- Write a שׂ that starts a word before a shva, as in Sde and Sderot, with ס instead (סְדֵה דֹּב): the voice read שְׂדֵה as "Sh'de". Likewise a name the voice says wrongly in English, such as Spinoza ("Spinotza"), gets pointed Hebrew that sounds as it should (סְפִּינוֹזָה).
- A name the voice stresses wrongly whatever its pointing is respelt in Latin letters with an acute accent on the stressed vowel, as Arlosoroff is "Arlózorov": a meteg or an English spelling didn't move the stress reliably.
- A name set to `null`, such as Allenby or Theodor, is said in English. It stays on the list so that drafting doesn't add it again. A longer English phrase set to `null` keeps the names inside it English too, as "Port Said" does for the Hebrew name Said.
- The name alone, not its possessive: "Alterman", not "Alterman's".
- One spelling per name in the text, where it's one person or place: Achuzat Bayit, not Ahuzat Bayit as well. Different people keep their own spellings, such as Mordechai Rabinovich and Yehoshua Rabinowitz.
- Pointing follows modern Israeli speech. Where the guide points a name, as in its heading "אֲבוּקה", start from that.

Claude drafts the list, as the last part of `translate-street-guide` (see [Translating it](#translating-it)). For each story told on a street, it gets the Hebrew entry, the English as it will be said, and the names in it already on the list, and answers with the other names that should be in pointed Hebrew, following the rules above, and whether it's sure of each. Each is added to the list and printed, with "(not sure)" for one to check. A name is left out, and printed, if the story doesn't say it as whole words, if its Hebrew isn't pointed on every word, or if it's on the list already: a name keeps the pointing it was first given, so fixing one by hand in the list holds. Each story has a `names_hash` of its Hebrew and its English as said, so a run only asks again about the stories that have changed. A new prompt or model doesn't ask again about every story, since that costs money: to have a run ask again about some, delete their `names_hash`. The prompt is in `src/derech_agav_pipeline/street_guide/point_names.py`.

### Recording the stories

The stories are recorded with Gemini's text to speech, model `gemini-3.8-flash-tts`, voice Sadaltager, with the style in `src/derech_agav_pipeline/recordings/record.py` ([ADR 0024](../docs/adr/0024-narrate-with-gemini-tts-names-in-pointed-hebrew.md)). `./go record-stories NAME...` records the named stories, by English or Hebrew name, from their spoken text (see [Pointed names](#pointed-names)). Gemini ends every take with a fifth of a second or so of loud noise, sometimes straight after the last word, so the step cuts it, by loudness, and any silence before it, then fades in over 20 ms, since a take can start mid-word at full volume, and out over 30 ms and adds half a second of silence before and after, so a story doesn't launch straight in or stop dead. Gemini sends a WAV file, so the step reads its samples, not its header, which would play as a click. It asks for the takes through Gemini's [Batch API](https://ai.google.dev/gemini-api/docs/batch-api), 25 stories to a batch (`--batch-size` changes that), sending every batch at once and waiting for them together, with each batch's re-takes sent as soon as its checks are done: a batch costs half as much as asking for each take on its own and isn't held to the limit of about 100 requests a day. A batch usually comes back in a few minutes, but Gemini allows it up to a day, so the step waits up to 5 hours for each and then gives up. It says when it sends each batch, and every five minutes while it waits, how far the batch has got ("running, 12 of 25 done"), so the run's log shows it's still going. A story whose take fails is printed and left out, to record again later. Each take is then checked, in `src/derech_agav_pipeline/recordings/check.py`: Gemini (`gemini-3.8-flash`) listens to it beside its text, as the app shows it and as it was recorded, with its names in pointed Hebrew, and lists any name or word said differently from how it's written ("el Parchi" for HaParchi), left out or said twice, and a take far slower or quicker than the voice's usual 13 or so characters a second is flagged too, as a take that says its text twice is. A flagged story is taken again, up to four more times (`--retakes` changes that), and the take with the fewest problems is kept. One still flagged keeps its `problems` in `data/processed/recordings.json`, each with what was `written` and what was `heard`. It says each story as it's recorded, with any problems, and each one it takes again. It writes each recording as a 64 kbit/s mono MP3 named by its SHA-256 into `out/recordings/`, and lists it in `data/processed/recordings.json`, by the story's Hebrew name, with its SHA-256, which says where it is on R2 (`app/audio/<sha256>.mp3`), length in seconds, `recording_hash` and `recorded_at`, when it was recorded, in UTC.

`recording_hash` is a hash of the spoken text, the model, the voice and the style, so a story is only recorded again when one of those changes. Takes differ from run to run, so `--again` records the named stories again anyway, for a better take.

It needs `GEMINI_API_KEY`, and costs money, so it's usually run from the **Record stories** workflow in the Actions tab, on a branch: give it the stories, one per line, and tick "again" for a new take. The workflow uploads the new recordings to R2 and commits `data/processed/recordings.json` back to the branch, for the pull request to be listened to on the review page before it merges. The app gets the new recordings once the pull request merges and the stories are published.

To listen to them, open the link in the run's summary: a web page on R2, `review/<branch>.html`, with every story the branch has recorded, its audio, the text the app shows and the spoken text. Stories whose take still has problems come first, with what was written and heard, then the rest, newest take first, with when each was recorded, in Israel time, and the stories new or re-taken since `main` marked. Recordings made before takes were timed come after, those new or re-taken first. Run the workflow with no stories to only make the page. `./go review-recordings BEFORE` builds the same page as `out/review.html`, marking the stories new or re-taken since `BEFORE`, an earlier `recordings.json`; the page plays the recordings from R2, by links relative to `review/`, so they only play once the page is on R2 too.

### Finding the pictures

Each story shows a real picture of who or what it's about, where Wikimedia Commons has one we can use ([ADR 0037](../docs/adr/0037-real-pictures-from-wikidata-and-commons.md)). `./go find-pictures` finds them, for every story, or only the named ones, by English or Hebrew name. For each story it:

1. Searches Wikidata by the story's English name and its Hebrew name, in the usual order ("חיים נחמן ביאליק", not the guide's "ביאליק, חיים נחמן"), without titles such as Rabbi, Dr. or הרב. Entries that are only a name, such as "Bialik (family name)", or a disambiguation page are left out.
2. Asks Claude which of the entries found the story is about, from the story's English name and text and each entry's name, description and dates, or none, and whether it's sure. People often share a name (three biblical Abimelechs, a footballer called David Elazar), so it checks the facts, and it answers none when in doubt: a missing picture is better than a wrong one. Haiku (`claude-haiku-5-5`) answers first, for very little, and Opus (`claude-opus-5-5`) answers again about only the stories Haiku is unsure of or couldn't answer, and its answer stands. Each model's stories go to Claude in one batch, through its [Batch API](https://platform.claude.com/docs/en/build-with-claude/batch-processing), at half the price; a batch usually takes minutes. The prompt is in `src/derech_agav_pipeline/pictures/pick.py`.
3. Takes the entry's picture on Commons, its Wikidata `P18`, if its licence lets the app show it, cropped, with a credit: public domain, CC0, CC BY or CC BY-SA. Not GFDL, GPL, or licences that forbid changes or commercial use.
4. Crops it square for the app's players: around the face, with room for the whole head and the top of the shoulders, when the entry is a person and OpenCV finds a face; otherwise the top of a tall picture, where a portrait's head is, or the middle of a wide one. It's saved at 768 by 768 pixels, about as wide as the full player shows it on a large phone, as a WebP, named by its SHA-256, into `out/pictures/`.

It lists every story it looked up in `data/processed/pictures.json`, by the story's Hebrew name, with its `wikidata` ID, or `null`, and its `picture`, or `null`: the picture's `sha256`, which says where it is on R2 (`app/pictures/<sha256>.webp`), and `credit`, the picture's `author`, `licence`, `licence_url` and `source`, its page on Commons. Each has an `input_hash` of the story and Claude's prompt and models, so a story is only looked up again when one of those changes, or when it's named with `--again`. Each also has the `picture_size` it was cropped at: when that changes, the next run crops the pictures again from the entries Claude picked, without asking Claude again. A story Wikidata answers with an error for is left out, and looked up on the next run. It prints how many stories it found pictures for.

It needs `ANTHROPIC_API_KEY`, and costs money: about half a US cent a story. So it's run from the **Find pictures** workflow in the Actions tab, on a branch: give it stories one per line, or none for every story not yet looked up, and tick "again" to look the named ones up again. The workflow uploads the new pictures to R2 and commits `data/processed/pictures.json` back to the branch, and links a page on R2, `review/pictures-<branch>.html`, with every story's picture, credit and Wikidata entry, for checking before the pull request merges. `./go review-pictures` builds the same page as `out/pictures.html`, which shows the pictures only once it's on R2, like the recordings page. To drop a wrong picture, set the story's `picture` to `null` by hand: later runs keep it so, until the story's text changes.

To choose a story's picture by hand, add it to `data/processed/picture-choices.json`, by its Hebrew name, with its English `name` to tell people which it is and the Commons `file` to use, its name without "File:", as in `"Ibn_Gabirol,_Caesarea.jpg"`, or `null` for no picture. Add a `part` to use only part of the file: its left, top, width and height, each as a fraction of the picture's, as in `[0.5, 0, 0.5, 1]` for the right half of a picture of both sides of a coin. The next run crops and credits that file as above, and records it in the story's `chosen`, and Claude is never asked about the story. Use it when the entry is right but its picture isn't the best one, such as a painting where Commons has a photo, or when Claude picked the wrong entry.

A picture that isn't on Commons, such as a page of a public domain manuscript a library shares itself, is saved in `data/raw/pictures/` and chosen with `image`, its path from `pipeline/`, in place of `file`, with a `part` and the `credit` to show, written by hand with the same fields as a Commons picture's. No face is looked for in it, so the `part` should frame the person. Only use it for public domain work, where the library's own licence covers its photo but not the work.

### Matching it to the streets

When `build-street-shapes --add-new-streets` adds a row for a new street, it also links the street to its entry in the guide, by comparing their Hebrew names, in the row's `guide_entry` and `guide_entry_matched_by`. The two sources write names differently: "שדרות רוטשילד" in OpenStreetMap is "רוטשילד, בנימין אדמונד דה, הברון" in the guide. So names are compared as sets of words, without Hebrew points, punctuation, street types like "שדרות" or "סמטת", or titles like "הרב" or "ד\"ר". A street matches an entry when:

1. their words are the same (`"same name"`), or else
2. only one entry is similar (`"similar name"`): spelled the same once ו and י are left out, or with the street's words among the entry's, as in "ריינס" and "ריינס, יצחק יעקב". The guide's other names for an entry count here too.

A pointer leads to the entry it points to. An entry whose name another entry shares, like the two called "יעקב", is never matched automatically, since the name can't say which is meant.

A street with no entry says `"none"`. A new row with anything but `"same name"` is left with `"checked": false` for a person, or Claude, to check (see [Checking new streets](#checking-new-streets)). To fix one, set its `guide_entry` to the entry's Hebrew `name` exactly as `street-guide.json` has it, or `null` when the street has no entry, and set `guide_entry_matched_by` to `"by hand"`.

Most streets with no entry are numbered streets, bridges, parks and squares. Most entries with no street are for streets that have since been renamed or aren't walkable, and photo captions the parser took for entries, and about 60 from the PDF of the streets named since 2005 are for streets that OpenStreetMap doesn't have yet, or doesn't have inside the city's walkable streets; a refresh that brings them in matches them as usual.

## The stories file

`./go build-stories` writes `out/stories.json`, everything the app needs about the stories it plays ([ADR 0033](../docs/adr/0033-keep-stories-in-their-own-file-found-by-street-id.md)). It has a `format` number, for the file's shape, and a `stories` list, sorted by guide entry, each with:

- `id`: the guide entry's Hebrew heading, which identifies the story. It isn't shown: the app uses it to play each story once per walk, to list the walk's stories and as the lock screen's media ID. It's the Hebrew heading rather than the English name because the English names aren't unique (two stories are both "Righteous Among the Nations") and change when names are respelled (Judah Leib became Yehuda Leib), while the headings come straight from the guide, are all different and rarely change. The street index's `guide_entry` points to it too. It isn't a street ID: one story can belong to several streets, like Nordau Boulevard and Nordau Alley.
- `name`: the English name of who or what it's about, from the translation.
- `text`: the English text, starting with its opening in place of the words it replaces (see [Translating it](#translating-it)).
- `recording`: the recording's `sha256` and length in `seconds`, from `data/processed/recordings.json`.
- `picture`, if it has one: the picture's `sha256` and `credit` (`author`, `licence`, `licence_url` and `source`), from `data/processed/pictures.json`. A story without one has no `picture`.

The file gives no addresses. The app finds each recording at `app/audio/<sha256>.mp3` and each picture at `app/pictures/<sha256>.webp`, under the one address built into it, `https://files.derechagav.com`.
- `streets`: the permanent IDs of the streets whose row in the street index names this entry.

Only stories with a recording and at least one street go in. The app finds the story for the street you're on by its ID, so the street shapes don't say which story a street has. The code is in `src/derech_agav_pipeline/stories/`.

It isn't committed: CI builds it when it publishes the stories (see below), and the app downloads it ([ADR 0035](../docs/adr/0035-download-the-stories-from-the-manifest.md)). Run it yourself to look at the file.

### Publishing the stories and the map

On a merge to `main` that changes the stories, the map or its style, the Pipeline workflow's **publish-manifest** job, which runs after publish-map, publishes them to R2 for apps to download without a new release ([ADR 0034](../docs/adr/0034-point-the-app-to-the-current-stories-with-a-manifest.md), [ADR 0041](../docs/adr/0041-point-the-manifest-to-the-map.md)). It's the only job that writes the manifest, so publishing one can't undo the other:

1. `build-stories` builds the stories file. It comes out the same for the same stories, so building it when only the map changed leaves it as it is.
2. `build-manifest` checks that every recording the stories file lists is on R2 under `app/audio/`, where Record stories uploads them, and fails if one isn't. Then it writes the manifest, with the map publish-map just built, or else the map the manifest on R2 names now, and `src/derech_agav_pipeline/map/style.json`.
3. CI uploads the stories file under its SHA-256, `app/stories/<sha256>.json`, and the style, `app/style/<sha256>.json`, which never change, then the manifest, `app/manifest/v2.json`, last.

The manifest is the only file on R2 that changes, and the only one with a version in its name. Every other file is named by its SHA-256, so a new version is a new file. The manifest is small, cached for five minutes, and says which stories file and which map are current:

```json
{
  "format": 2,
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

`format` and the `v2` in its address are the manifest's format version, not the stories' version: fixing a story keeps them at 2. They cover everything the manifest points to, the map included, and only go up for a change an installed app can't read, such as renaming a field it uses or a layer of the map; then CI writes both the old and new manifest while older apps are still installed. (Going from 1 to 2, when the addresses left the stories file, only debug builds were out, so the old `app/v1/manifest.json` was left as it was: older builds keep the stories they have and get no more updates.) A new field an older app can ignore doesn't count. Running the Pipeline workflow by hand from the Actions tab, on `main`, builds the map again and publishes it and the stories whether or not they changed.
