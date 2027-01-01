# Derech Agav

An Android app for walking Tel Aviv. It works out which street you're on and tells you about the person it's named after, as audio and text, with an image of who or what it's about. Walk a street to unlock its full story, colour it in on the map and add its namesake to your collection.

The stories start from the municipality's street guide, translated into English and recorded, with an image of each namesake. The images are painted with Google Gemini. The map comes from OpenStreetMap. A content pipeline builds all of these and publishes them to Cloudflare R2, and the app downloads them, so stories and the map can change without a new app.

## Repo layout

| Folder | What |
| --- | --- |
| [`app/`](app/README.md) | Android app (Kotlin, Jetpack Compose): how to install, build and test it |
| [`pipeline/`](pipeline/README.md) | Content pipeline (Python, run in Docker): the map, street shapes, stories, recordings and images |
| [`review/`](review/README.md) | Review site (HTML and JavaScript): every published story on one page, to check images, recordings and text without the app |
| `website/` | The [privacy policy](https://files.derechagav.com/privacy), a plain web page that Google Play and the app link to |
| [`docs/product.md`](docs/product.md) | Product: audience, screens, gamification, what comes later |
| [`docs/design.md`](docs/design.md) | Design: colours, type, buttons, images, copy |
| [`docs/gemini-portraits.md`](docs/gemini-portraits.md) | Gemini images: the style, its prompt and how to make them |
| [`docs/adr/`](docs/adr/README.md) | Architecture decision records: why things are built the way they are |

See [CONTRIBUTING.md](CONTRIBUTING.md) for how we work, and the CI workflows.

## License

Copyright 2026–2027 Stuart Izon. Different parts of the project have different terms:

| What | Terms |
| --- | --- |
| The code, its docs and everything not listed below | [Apache License 2.0](LICENSE) |
| Our stories, recordings and images: the English story text, the captions, the recordings and images on files.derechagav.com, and the images and screenshots in this repo | [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/): share and adapt them, but not commercially, and credit "Derech Agav" with a link to this repo |
| Data from OpenStreetMap: the map and street shapes on files.derechagav.com, `pipeline/data/lookup/street-index.json`, `pipeline/data/lookup/neighborhoods.json` and the street shapes in the app's tests | © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), under the [Open Database License](https://opendatacommons.org/licenses/odbl/1-0/) |
| The Hebrew street guide, `pipeline/data/raw/street-guide.json` | By Yehiam Padan, courtesy of the Tel Aviv-Yafo Municipality, which lets anyone use it and asks for credit. Mostly from the [Hebrew Wikisource copy](https://he.wikisource.org/wiki/מדריך_רחובות_תל_אביב_יפו), under [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| The street register, `pipeline/data/raw/street-register.json` | From the Population and Immigration Authority's [street register](https://data.gov.il/he/datasets/population_authority/israel-streets-synom) on data.gov.il, under [its terms](https://data.gov.il/he/terms-of-use) |
| The Rubik font | © The Rubik Project Authors, under the [SIL Open Font License 1.1](https://openfontlicense.org) |

The English stories are translated and adapted from the Hebrew street guide. Anyone who reuses them should credit the municipality too.

The Derech Agav name and icon aren't licensed for reuse. To use the stories, recordings or images commercially, write to feedback@derechagav.com.
