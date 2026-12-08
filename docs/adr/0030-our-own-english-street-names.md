# 0030. Keep our own English name for each street

Date: 2026-12-08

## Context

The app shows and says each street's English name: in the players, the street picker, the spoken intro and on the map. There are three places it could come from, and none can be used as it is:

- **OpenStreetMap's `name:en`**, which the app used. 1,986 of the 2,236 streets have one, but some are misspelled ("Reding", "Slominsky", "Elisabeth Begner"), surname first ("Avidan Shimon"), the wrong person, or not a name at all ("2 South" for Derech Tel Aviv), and they don't agree on how to write street types ("Sderot Rothschild", "Nordau Avenue"). 22 streets with a story have none, so they showed in Hebrew.
- **The city's GIS street layer**, whose English names match most streets by register code, but are 93% in capitals, surname first, and have typos of their own ("SHNDLER OSKAR").
- **The national street register**, which is Hebrew only.

The guide's English translation names the people streets are named after, so it can't stand in for a street's name ("HaYarkon" is named after the Yarkon River), and 350 streets with a story spelled the same name differently from their translation.

## Decision

Each row of the street index has the street's English name, `name_en`, and where it came from, `name_en_from`. It starts as OpenStreetMap's name, and a person checks it against written rules and changes it by hand where it's wrong. The street shapes build writes it into the street shapes, so the app shows it, and the map build writes it over OpenStreetMap's `name:en` in a copy of the extract before the tiles are built, so the map labels the street with it too. Ways are matched by Hebrew name, as the street shapes are, so a street of the same name over the city line is labelled the same way, and a street whose row has no English name, such as a numbered one, has none on the map either. The rules are in [pipeline/README.md](../../pipeline/README.md#english-names).

The street's name is decided from the Hebrew name, OpenStreetMap and the guide's Hebrew entry, not from the translation, so the street index doesn't depend on the translation. The translation follows the street's spelling instead, so a person is spelled the same in the story as on the street. Only people's names follow the streets: places, groups and words keep their usual English spelling in the story text (Haganah, Beersheba). `translate-street-guide` respells it: Claude is asked only which names in an entry to respell to match its streets and the streets its Hebrew text mentions, and the code makes the changes, so the translation isn't redone.

## Alternatives considered

- **OpenStreetMap's names, with the person's name respelled to match in the app.** It kept OpenStreetMap's mistakes on screen and needed a spelling rule in the app.
- **Correct OpenStreetMap itself.** Its English names should follow the signs, not our rules, and fixes would only arrive with the next monthly refresh.

## Consequences

- One place to fix a street's English name, reviewed in a pull request like story text.
- A new street's row needs its English name checked along with its ID and story, so the refresh workflow's pull requests take a little longer to check.
- When OpenStreetMap improves a name, the index doesn't pick it up by itself.
