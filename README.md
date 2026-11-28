# Derech Agav · דרך אגב

*By the way: the stories behind Tel Aviv's street names.*

An Android app that works out which street you're walking down and tells you about the person it's named after, as audio, text and an illustrated portrait. Walk a street to unlock its full story, colour it in on the map and add its namesake to your collection.

It covers Tel Aviv only, and is likely to stay that way.

## Status

Early design. Nothing is built yet. The first milestone is a throwaway test app with a MapLibre map of Tel Aviv, live street detection on real walks, and on-phone speech reading a few hand-written stories.

## Repo layout

| Folder | What |
| --- | --- |
| `app/` | Android app (Kotlin, Jetpack Compose) |
| `pipeline/` | Offline content pipeline (Python) |
| `schema/` | Shared contract: content JSON Schema and manifest format |
| `map-style/` | MapLibre style |
| `docs/product.md` | Product and design: screens, look, gamification, copy rules |
| `docs/adr/` | Architecture decision records |

See [docs/product.md](docs/product.md) for the screens, look and product decisions, [docs/adr](docs/adr/README.md) for why things are built the way they are, and [CONTRIBUTING.md](CONTRIBUTING.md) for how we work.

## Not in v1

Search · themed walks · "on this day" · Hebrew text and narration · iOS · AR.
