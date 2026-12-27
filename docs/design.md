# Design

How the app looks and sounds. The colours and type are in code in `app/src/main/kotlin/com/derechagav/ui/theme/`, and the map's in the pipeline's `map/style.json`; this file says how to use them.

## Principles

- **Bright and playful, drawn from Tel Aviv:** an illustrated travel map in the colours of the city's sea, sand and bougainvillea.
- **Bold accents on neutrals:** pink, blue and yellow, as in the Bauhaus art of the White City's era (Kandinsky taught there), on sand, white and ink.
- **One pink thing to press per screen:** its main action. Everything else stays neutral.
- **Native on Android:** Compose's own Material 3 components in our colours, with no custom edges or ledges.
- **Made for walking:** portrait only, held in one hand, and nothing needs looking at during a walk.

## Colour

| Colour | Hex | Use |
| --- | --- | --- |
| Sand | `#F7EEDC` | Screen background |
| Sea blue | `#1D5FA8` | Banners |
| Light sea | `#7FB8E6` | Water, initials behind a missing image |
| Bougainvillea pink | `#E0408A` | The main action, the location dot, the city limit |
| Sunshine | `#F5C242` | Accent |
| Ink | `#1E2A3A` | Text |
| Walked pink | `#F8BBD7` | Walked streets, and what stands for them elsewhere. Never buttons |

Each colour has darker and lighter shades in `Color.kt`, such as a deeper sand for tonal buttons and muted inks for secondary text.

### The map

| Map | Hex |
| --- | --- |
| Land | `#F3E4C4` |
| Sea and water | `#7FB8E6` |
| Beaches | `#F9D98A` |
| Parks | `#A9D59A`, with trees in `#6FAE5E` |
| Streets | `#FFFFFF`, cased in `#E2CC9F` |
| Walked streets | `#F8BBD7`, the same width as other streets |
| Outside Tel Aviv-Yafo | Sand at 55% over everything, labels included |
| City limit | Dashed pink `#E0408A` on a white halo |

Street labels are plain white, and streets with only a municipal number have none. The pink dot is the only location marker.

## Type and icons

- [Rubik](https://fonts.google.com/specimen/Rubik) (Regular, Medium, Bold and ExtraBold), which also covers Hebrew.
- [Material Symbols](https://fonts.google.com/icons) Rounded, filled, copied in as vector drawables.
- **Names in the full player** stay on one line, so the controls under them never move between stories. A name too long for the line scrolls round and round, as in a music app.

## Buttons and surfaces

- **Main action:** a filled pink pill, such as Get started. White on a coloured background, like the blue banner.
- **Secondary:** a tonal pill in deeper sand, such as Send feedback.
- **Start a walk:** a pink floating action button stretched into a bar, as wide as the mini player that replaces it.
- **End walk:** an elevated white pill with a pink stop square and ink words, floating over the full player's text. The square is taller than the words, so it isn't mistaken for a bullet point. Before the first story it's Cancel, with words only.
- **Stop in the mini player:** a bare white icon that ends the walk, not only the story, after asking. It sits inside play/pause, which keeps the corner.
- **Previous and Next:** bare icons in muted ink, never greyed out.
- **Play/pause in the full player:** a large filled pink circle.
- **Icon-only buttons:** flat circles, such as the minimize arrow and the banner's ×.
- **Map buttons:** My location is a white floating action button; My Tel Aviv is a round avatar.
- **Dialogs:** text buttons on the right.
- **Disabled:** solid grey with white words, so it still shows over the map.
- **Floating cards** (banners, mini player, End walk) share one soft shadow.

## Images

- Every story's image is a [Gemini image](gemini-portraits.md): one painted style in muted colors, not the app's own, showing one scene that's still clear at icon size.
- A rounded square in the players, a circle in the walk's summary, and the whole square, uncropped, on the cards in My Tel Aviv.
- An image has a small line under it only when its scene needs explaining, in a few words with no full stop. The space for it stays, so nothing moves between stories.
- No image: initials on light sea. While an image loads: plain light sea.

## Story cards

In My Tel Aviv, each story you've heard is a card to collect, two in a row.

- **Card:** satin in a jewel color with a thin gold edge, the whole image in a double gold line with square corners, and the name in Rubik Medium on a cream plate with a gold edge, in the dark of the card's color.
- **Satin:** two soft folds of light, which slide the other way as the card scrolls, a little slower than it, as if the light stayed where it was. The gold keeps still, as moving it too is too much shine at once. Nothing moves while nothing scrolls.
- **Colors:** 17 jewel colors. A story always has the same one, but it doesn't mean anything yet.
- **Size:** all cards are the same, and so are the names, at 12.5 sp, the largest at which every one fits on two lines. Only when the phone's text is set larger does a name that no longer fits shrink.
- **Gloss:** a band of light crosses the cards once when the page opens, then every 45 seconds. There's none when animations are turned off on the phone.

## App icon

A corner of Tel Aviv, straightened, with Frishman and Dizengoff walked in pink to form ד (dalet), the first letter of דרך, on a deeper sand. The themed icon is the dalet alone, and the notification icon is a circle with the dalet cut out.

## Copy

- American English for all copy and content, including stories ("color in the map").
- Plain and matter of fact, especially about location: say what allowing it does.
- No interpuncts (·) or em dashes; use commas or separate lines.
