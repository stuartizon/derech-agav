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
| Sea blue | `#1F4E86` | Banners, the My location icon, the My Tel Aviv button, onboarding's headphones icon, and the number for a walk's time. The same blue as the Zionists' [story cards](#story-cards), so there's only one dark blue |
| Pale sea | `#CDE3F5` | Behind a walk's time and onboarding's headphones icon, both in sea blue, and the initials of a missing image, in ink. Also the person on the My Tel Aviv button and the small print on banners |
| Bougainvillea pink | `#E0408A` | The main action, progress bars, the location dot, the city limit. Onboarding's location icon is a darker shade, to match the dot |
| Sunshine | `#F5C242` | Accent |
| Leaf green | `#4F7A3A` | Onboarding's download icon, on a pale green, `#DDECD0`, as yellow is hard to see on sand. The same green as the Nature and everyday life [story cards](#story-cards), so there's only one dark green |
| Ink | `#1E2A3A` | Text |
| Walked pink | `#F8BBD7` | Walked streets, and what stands for them elsewhere, such as the counts of streets. Never buttons |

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

Street labels are plain white, and streets with only a number, in digits or Hebrew letters, have none. The pink dot is the only location marker.

## Type and icons

- [Rubik](https://fonts.google.com/specimen/Rubik) (Regular, Medium, Bold and ExtraBold), which also covers Hebrew.
- [Material Symbols](https://fonts.google.com/icons) Rounded, filled, copied in as vector drawables.
- **Names in the full player** stay on one line, so the controls under them never move between stories. A name too long for the line scrolls round and round, as in a music app.

## Buttons and surfaces

- **Main action:** a filled pink pill, such as Get started. White on a coloured background, like the blue banners.
- **Secondary:** a tonal pill in deeper sand, such as Send feedback.
- **Start a walk:** a pink floating action button stretched into a bar, as wide as the mini player that replaces it.
- **End walk:** an elevated white pill with its words and a stop square in the color of the story's group, floating over the full player's text, which fades out behind it, so it's clear there's more to scroll to. The square is taller than the words, so it isn't mistaken for a bullet point. Before the first story it's Cancel, in ink, with no square.
- **Stop in the mini player:** a bare white icon that ends the walk, not only the story, after asking. It sits inside play/pause, which keeps the corner.
- **Mini player:** in the color of its story's group, like the story's [card](#story-cards), with everything on it in white.
- **Full player:** in the same color, with everything on it in white too, and the story's text straight on the color, with no card. The picture is as wide as the name and controls, flat on the color with rounded corners and no shadow, and with nothing above it but the handle and the minimize arrow. Between stories, the color blends into the next one's as the picture slides, following the finger on a swipe. The phone's own icons at the top turn white. Before a walk's first story there's no group, so it's sand.
- **Previous and Next:** bare white icons, never greyed out.
- **Play/pause in the full player:** a large white circle, with its icon in the color of the story's group.
- **Icon-only buttons:** flat circles, such as the minimize arrow and the banner's ×.
- **Map buttons:** My location is a white floating action button, with its icon in sea blue; My Tel Aviv is a round avatar.
- **Banners:** sea blue, with white words and a white button.
- **Story download status:** in About, its icon is pink while downloading or once it's done, ink while waiting for Wi-Fi and grey while offline. On the map it's ink, or grey while offline, so only the bar and Use mobile data are pink.
- **Dialogs:** text buttons on the right.
- **Disabled:** solid grey with white words, so it still shows over the map.
- **Behind the phone's clock and icons:** nothing at the top of a page. After a short scroll, a see-through strip in the page's own color fades in on the full player and About, so you can still read them. The map has no strip.
- **Floating cards** (banners, mini player, End walk) share one soft shadow.

## Images

- Every story's image is a [Gemini image](gemini-portraits.md): one painted style in muted colors, not the app's own, showing one scene that's still clear at icon size.
- A rounded square in the players, a circle in the walk's summary, and the whole square, uncropped, on the cards in My Tel Aviv.
- An image has a small line under it only when its scene needs explaining, in a few words with no full stop. The space for it stays, so nothing moves between stories.
- No image: initials in ink on pale sea. While an image loads: plain pale sea.

## Story cards

In My Tel Aviv, each story you've heard is a card to collect. The cards are in eight groups, such as Places, each split into subgroups, such as Kibbutzim. Searching shows the cards that match two in a row, whatever their group.

- **Card:** the whole image up to the edges, a thin gold line, and the name in white Rubik Medium on the color of the story's group. Rounded corners, with a shadow mostly below, so the gaps between cards stay clean.
- **Colors:** each group has its own: blue, burgundy, green, steel, brown, purple, teal and charcoal, all dark enough for white text. They come with the stories, from the pipeline's [story groups](../pipeline/README.md#the-stories-file).
- **Main page:** a band for each group, in its color, with its name and how many of its stories you've heard, and a picture painted for it. The picture has no background or edge of its own: the people or things in it stand straight on the band's color, which gets smoothly lighter toward the right, behind them. All eight show once you've heard a story, even those with nothing heard. Before that, there are no tabs or bands, only a message in the middle that says stories collect here. Bands are 80 dp high and 10 dp apart, so about seven show at once, and names fit on one line.
- **Group page:** its subgroups from top to bottom, each with a count, a bar in the group's color and its cards side by side, to swipe through. Their names are 17 sp, and fit on one line beside the count on a phone 360 dp wide. About two and a half cards show, so it's clear there are more. Subgroups with nothing heard show only their name, count and empty bar, with no places for the missing cards. They come after the ones with a story heard, so nothing empty is above your cards. Otherwise subgroups keep the order set by hand in the story groups. The group's total is only on the main page.
- **Opened card:** tapping a card opens its story, with the same look as the full player but no previous or next: the large picture with its caption, the name and the text, in white on the group's color. It leaves out the street, as a story can be told on several. The card grows into the page from its own place, its picture moving and growing with it, and shrinks back into it when it's closed by the arrow, Back or pulling the page down, at the same speed each way. The page stays solid while it moves, and its words turn into the card's name and gold line before it lands, so the card never shows through it.
- **Playing an opened card:** nothing plays until asked. A white Play story pill floats at the bottom, where End walk is on a walk, and stretches into a small player with play/pause and a bar to drag, in the group's color. During a walk it isn't there, and nothing else on the page moves. Closing the card stops the story, and leaving the app pauses it. The screen stays on while it plays.
- **Size:** all cards on a page are the same, and so are the names, at the largest size at which every one fits on two lines: 14 sp with two cards in a row, and 12.5 sp in a subgroup. Only when the phone's text is set larger does a name that no longer fits shrink.

## App icon

A corner of Tel Aviv, straightened, with Frishman and Dizengoff walked in pink to form ד (dalet), the first letter of דרך, on a deeper sand. The themed icon is the dalet alone, and the notification icon is a circle with the dalet cut out.

## Copy

- American English for all copy and content, including stories ("color in the map").
- Plain and matter of fact, especially about location: say what allowing it does.
- No interpuncts (·) or em dashes; use commas or separate lines.
