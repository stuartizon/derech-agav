# Derech Agav · דרך אגב

*By the way: the stories behind Tel Aviv's street names.*

An Android app that works out which street you're walking down and tells you about the person it's named after, as audio and text, with a picture of who or what it's about. Walk a street to unlock its full story, colour it in on the map and add its namesake to your collection.

It covers Tel Aviv only, and is likely to stay that way.

The stories start from the Tel Aviv-Yafo Municipality's street guide, translated into English and recorded, with a picture of each namesake from Wikimedia Commons. The map comes from OpenStreetMap. A content pipeline builds all of these and publishes them to Cloudflare R2, and the app downloads them, so stories and the map can change without a new app.

## Repo layout

| Folder | What |
| --- | --- |
| [`app/`](app/README.md) | Android app (Kotlin, Jetpack Compose): how to install, build and test it |
| [`pipeline/`](pipeline/README.md) | Content pipeline (Python, run in Docker): the map, street shapes, stories, recordings and pictures |
| [`docs/product.md`](docs/product.md) | Product and design: screens, look, gamification, copy rules |
| [`docs/adr/`](docs/adr/README.md) | Architecture decision records: why things are built the way they are |

See [CONTRIBUTING.md](CONTRIBUTING.md) for how we work, and the CI workflows.

## Not in v1

Search · themed walks · "on this day" · Hebrew text and narration · iOS · AR.
