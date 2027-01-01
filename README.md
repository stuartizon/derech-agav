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

The code is under the [Apache License 2.0](LICENSE). The stories, recordings and images are under [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/), and data from elsewhere keeps its own terms. See [LICENSING.md](LICENSING.md) for what's under which, and how to give credit.
