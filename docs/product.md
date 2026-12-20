# Product and design

What the app is for, how it looks, and how a user moves through it. The architecture decisions behind it are in the [ADRs](adr/README.md).

The screens are drawn on the design canvas, the claude.ai artifact [Tel Aviv street names app — first screens](https://claude.ai/artifact/Tq7wh3tJyBrSZinFEC99yL). It isn't finished. Where it and this file differ, this file wins.

## Audience

Tourists and locals walking in Tel Aviv. English first, with Hebrew later ([0014](adr/0014-english-only-in-v1-built-for-hebrew.md)).

## Name

**Derech Agav** (דרך אגב, "by the way"). It works as a pun in both languages, because דרך means "road" or "way". It's spelled "Derech", not "Derekh".

The store tagline is "The stories behind the street names". "By the Way" alone is too generic to find in a store search.

## Look

Bright and playful, drawing on Tel Aviv itself: an illustrated travel map style, and the circles and half-circles of the White City's Bauhaus buildings. Like Bauhaus art (Kandinsky taught there), pink, blue and yellow are bold accents on neutral sand, white and ink. Each screen has one pink thing to press, its main action, and everything else stays neutral. Light pink is only for walked streets on the map, never buttons.

| Colour | Hex |
| --- | --- |
| Sand | `#F7EEDC` |
| Sea blue | `#1D5FA8` |
| Light sea | `#7FB8E6` |
| Bougainvillea pink | `#E0408A` |
| Sunshine | `#F5C242` |
| Ink | `#1E2A3A` |

The map has its own colours, from the design canvas. The map also shows the edges of Ramat Gan, Givatayim, Bat Yam and Holon, so the land outside the city is faded and the city limit is drawn in pink, to keep the focus on Tel Aviv:

| Map | Hex |
| --- | --- |
| Land | `#F3E4C4` |
| Sea and water | `#7FB8E6` (light sea) |
| Beaches | `#F9D98A` |
| Parks | `#A9D59A`, with trees in `#6FAE5E` |
| Streets | `#FFFFFF`, cased in `#E2CC9F` |
| Walked streets | `#F8BBD7` (soft pink), the same width as other streets |
| Outside Tel Aviv-Yafo | Sand `#F7EEDC` at 55% over everything, street names included |
| City limit | Dashed pink `#E0408A` on a white halo |

The font is [Rubik](https://fonts.google.com/specimen/Rubik) (Regular, Medium, Bold and ExtraBold), which also covers Hebrew.

Icons are [Material Symbols](https://fonts.google.com/icons) Rounded, filled, copied into the app as vector drawables.

**Buttons** follow Material 3, so the app feels native on Android (and a later iPhone app can feel native on iOS). They're Compose's own Material components, in our colours, with no custom edges or ledges:

- The main action is a **filled** pill in pink, such as Get started. On a coloured background, like the blue banner, it's white instead.
- Secondary actions are **tonal** pills in a deeper sand (`#EFE2C6`), such as About's Send feedback.
- The full player's Previous and Next are bare icons in muted ink (`#4A5568`), with no container, as in music apps. They're never greyed out.
- The one action floating over the map, Start a walk, is a pink **floating action button stretched into a bar**: a rounded square with a soft shadow, as Material draws it, as wide as the mini player that takes its place.
- End walk (Cancel while a walk is starting), floating over the full player's text, is an **elevated** pill: white with ink words, no icon, and a soft shadow. A stop icon by the play controls would read as stopping the story.
- Dialogs use **text buttons**, on the right.
- Icon-only buttons are **flat** circles, such as the player's minimize arrow and the banner's ×. The play/pause button in the full player is a large filled circle in pink.
- Cards that float over the map, such as the banner and the mini player, have the same soft shadow, as does End walk.

**App icon:** a corner of Tel Aviv, loosely based on the real map but straightened, so the walk reads as a proper letter. Frishman and Dizengoff are colored in pink, as walked streets are, and together they form the letter ד (dalet), the first letter of דרך. The walk starts and ends at junctions, so it reads as streets walked rather than a drawn letter: the roof runs one block past Dizengoff to a side street, and the leg runs down to a diagonal street taken from the real map. The side streets run at angles, so it doesn't look like a grid. There's no location dot, and the letter is centered. The background is a deeper sand than the app's, so the white streets show at small sizes. The themed icon on Android 13 and later is the dalet alone. The walk notification's icon, in the status bar and on the lock screen, is a circle with the dalet cut out of it. A logo for outside the app isn't designed yet.

**Pictures** are real: each story's picture of who or what it's about comes from Wikimedia Commons, through its Wikidata entry, as it is, in colour or black and white, cropped square around the face ([0037](adr/0037-real-pictures-from-wikidata-and-commons.md)). Where its licence asks for a credit (CC BY and BY-SA, not public domain or CC0), a small caption under the full player's portrait gives its author and licence. It isn't a link. The street picker shows no pictures or initials, only street names, since you're choosing a street, not a person. Stories with no usable picture show initials for now.

## Screens and journey

Numbered as on the design canvas. Every screen is portrait only, since you hold the phone upright in one hand as you walk, and turning the phone sideways doesn't offer to rotate the app. Android 16 and later ignore this on tablets and foldables, which do rotate.

1. **Onboarding:** a welcome screen, shown until Get started is tapped once. After that the app opens on the map, and only clearing its storage or reinstalling it brings onboarding back. Resetting progress doesn't, since the stories stay downloaded. The "Derech Agav" name, with "דרך אגב" under it, sits at the top, over the sky of a flat illustration of the Tel Aviv seafront seen from Jaffa: towers and Bauhaus blocks along the curving shore, and a busy beach. The illustration sits right above the pitch and the feature lines, with a single "Get started" button and a short line underneath, wrapping as the screen needs: that Get started downloads the stories, about 800 MB, on Wi-Fi, and that no account is needed. The offline feature line says how many stories there are. Both numbers are rounded by hand, since they rarely change. Its sand fades into the screen's sand, and on taller phones its sky simply carries on upwards, so there's never a gap between picture and text. The illustration was generated with Gemini from photos of the seafront, then recoloured to the palette. There's no login ([0010](adr/0010-no-accounts-progress-on-the-phone.md)).
2. **Map:** the home screen, with no bottom navigation bar. At the top right is **My Tel Aviv**, a round generic avatar (a sea blue head and shoulders on a 40 dp light sea circle, with a white ring and a soft shadow, centered over My location; no user photos, as there's no sign-in). At the bottom right, as in Google Maps, is **My location**, a white Material floating action button that moves the map back to where you are. It sits 16 dp above the mini player's place, so it stays put whether the bottom holds Start a walk or the mini player. Until location is allowed, My location is there but greyed out, with Material's crossed-out crosshair (`location_disabled`), and does nothing. My Tel Aviv shows either way, under the location banner until location is allowed. There's no search in v1.
   - Once location is allowed, a pink **Start a walk** button is always on the map, a wide bar at the bottom, 56 dp tall and centered on where the mini player sits, with the Material Symbols Rounded `directions_walk` icon. Until then the banner is the only way to allow location, so Start a walk is there but greyed out (solid grey with its white words) and does nothing.
   - **2a, before permission:** a blue banner reading "Allow precise location", with the small print "Show where you are on the map" and an **Allow** button. There's no way to dismiss the banner, since the app can't do anything without location ([0025](adr/0025-say-plainly-what-location-is-for.md)).
   - **2b, declined:** the banner stays. **Allow** asks again, and once Android stops showing its prompt, after two refusals, it opens the app's settings instead.
   - **Location turned off:** with location allowed but turned off for the whole phone, a banner in the same place, and in the same blue, reads "Location is turned off", with the small print "Walks need it to find your street" and a **Turn on** button that opens the phone's location setting. It shows as soon as location goes off and goes as soon as it's back on. Until then the map is as it is without permission, with no location dot, so a walk can't start: Start a walk is greyed out, and the My location button is greyed out with a crossed-out crosshair, and neither does anything. It comes before the notifications banner, so there's still only one banner at a time. If location is turned off during a walk, the walk carries on and the story playing finishes, but no new story can start until it's back on. Since the phone is likely in a pocket, a notification of its own, which makes a sound or buzzes, says "Location is turned off" with "Turn it on to keep hearing stories on your walk" and **Turn on**, which opens the location setting, as tapping it does. It goes once location is back on or the walk ends. If notifications aren't allowed, the map's banner is the only sign.
   - **2c, notifications:** once location is allowed, a banner in the same place, and in the same blue, reads "Turn on notifications", with the small print "For walks and story updates", laid out like the location banner, the same size, with **Allow** beside the words and an **×** (read out as "Not now") after it. Allow opens Android's prompt. It goes once notifications are allowed or it's answered either way, by the × or Android's prompt, and never comes back; notifications can still be turned on from About's Permissions row. Starting a walk doesn't ask ([0036](adr/0036-ask-for-notifications-with-a-banner-on-the-map.md)).
   - **2c, allowed:** the pink "you're here" dot, and Start a walk and My location working.
   - **2d, returning user:** walked streets are drawn soft pink and unwalked streets white. All street labels are plain white, with no highlighted or starred streets. Streets with no name yet, only a municipal number such as 1063, are drawn without a label, since the number means nothing to a walker. The pink dot is the only location marker.
   - A street is colored in soft pink the moment its story starts on a walk, since playing it unlocks it ([0006](adr/0006-unlock-a-story-when-it-starts-playing.md)). The street you're on is the same color as the other streets you've walked: the pink dot already shows where you are, and the mini player names the street. For now the colored streets last until the app closes; keeping them belongs to the collection.
3. **Ready to walk:** dropped. Starting a walk goes straight to the walk, and going on a walk is auto-play, so there's no auto-play switch.
4. **Walk mode:** a walk runs in a foreground service with a notification, so street detection and the stories carry on with the phone locked in a pocket. During a walk each street's story plays as you walk onto it; outside a walk nothing plays by itself. Starting a walk opens the full player. Until the walk's first story it can't be minimized, since there's nothing to show in the mini player: there's no arrow and no swipe down, its top says "STARTING YOUR WALK", End walk is **Cancel**, Android's Back does the same, and the notification says "Starting your walk" with Cancel. Once the first story starts, the notification becomes a media notification, also on the lock screen: the portrait, the street's name over the app's name, a progress bar you can drag to move the story, play/pause, and Previous and Next, which work as in the full player. The bar moves on as smoothly as the app's. It has no End walk, since a walk is ended in the app, where it asks first. Android shows it even if notifications were refused. Earbud and headphone buttons play and pause the story and go to the previous or next one, and unplugging headphones or disconnecting earbuds pauses it, so it doesn't carry on out loud. In the app, once the first story starts, its top says "WALK IN PROGRESS" over the minutes walked since that first story ("12 min"; how many streets you walked is in the walk summary), and a white **End walk** button floats at its bottom, over the story's text, which fades out behind it and can scroll clear of it. Before the walk's first story the full player says "Your first story is on its way". While the app can't yet tell which street you're on, as when you're standing still or at a corner, it asks "Which street are you on?" instead. The walk starts from where the map last found you, if that was in the last 30 seconds, so the streets usually show at once. Until it knows accurately where you are, it says so straight away, with no wait: a white pin with a question mark on a pink circle, like the walker's, "Can't find you yet", and "We can't pin down where you are yet. If you're indoors, step outside where your phone can see the sky. Your first story starts as soon as we know your street." When it has found you more than 30 m from any street you can walk along (a park, the beach, beside the Ayalon), it says the same way, with a white arrow on the pink circle, "Head for a street", and "Stories play on Tel Aviv's streets. Walk onto one and your first story starts." The list holds every nearby street with a story, the likeliest first, each by its English name beside its namesake's portrait. Only accurate readings (25 m or better) fill the list, with the streets within 30 m, so it stays short; a rough reading, as indoors, would list too many streets to be a useful choice, so it says it can't find you yet. Tapping one plays its story; walking on picks for you once the app is sure. The list keeps its order while it holds the same streets, so it doesn't move under your finger. The mini player only ever shows a story. There's no End walk on the map or the mini player, and no Start a walk button during a walk. End walk asks "End this walk?" in a Material dialog (Keep walking, End walk), since it can't be undone; if no story has played yet there's nothing to lose, so it ends at once. Ending a walk stops the story, stops the walk service and slides the full player away, leaving the map with no player. Then the walk summary rises over the map.
   - **4b, walk summary:** a Material bottom sheet over the colored-in map, shown straight after End walk and only then: it isn't kept, so once it's closed, or the app closes, it's gone. **Walk finished**, with "Nice walk. Here's how it went.", or "No new streets this time." when nothing is new. Three counts side by side, each on one line in a color of its own: the time walking ("25 min", or "2h 10m" from an hour) in pale green, every street walked ("41 streets total"), even those whose stories were skipped as you walked on quickly, in sand, and the new streets colored in, in the walked-street pink. Under them, **New stories heard**: the stories met for the first time, a story being new when one of its streets is colored in and none of its streets had been walked before, so walking a second street named after someone already met colors it in without a new face. Up to four show as faces with their names; more show as a row of overlapping faces, as many as fit across the screen so it never scrolls, with "Meir Dizengoff, Hayim Nahman Bialik and 28 others" under them. Faces with pictures come first, and a story without one shows its initials on light sea, as in the player. With nothing new there are no faces. **My Tel Aviv** (tonal) and **Done** (filled) sit at the bottom; swiping the sheet down is Done. Nothing about the walk itself is stored: only the streets walked are progress. Collecting shows here, in the pink streets and in My Tel Aviv, not as a card in the player.
   - Minimized, the story plays on in a slim mini player over the map, as in a music app: a small portrait, the person's name and the street, play/pause, and a thin progress line underneath. During a walk, each street's story plays in the mini player as you walk onto it. The walk keeps a list of its stories, in the order you first walked onto their streets, each story once: walking back onto a street, or along another named after the same person, neither adds it again nor plays it again. Every walk starts a fresh list, so streets already walked on earlier walks join it too. A new street mid-story waits for the story to finish, then the latest street's story plays, if it hasn't yet, skipping those in between, which stay in the list. A street turns pink only once its story starts, not for being in the list. As in Spotify, swiping the mini player left plays the next story in the list and right the previous one, from its start, however far into this one it is. The card follows the finger, with the next or previous story's card beside it, and springs back if there's no story that way. When the player moves to another story with Next or Previous, the card slides the same way. When a story ends and the newest street's story starts, skipping stories walked past in between, the card slides past the last few of them (up to three) to the new one, in about the time of a single slide, so you can see they're still there to go back to. With the screen off, the lock screen just shows the new story. Each story opens with a sentence written for it that says the street, or every street it's told on, and who or what it's named after, and reads on into the story ("Ezov is Hebrew for hyssop, a strongly scented plant."), so someone listening with headphones knows who it's about. The opening is part of the written text too, so the card shows what the voice reads. Tapping the mini player opens the full player: a large portrait, the person's name and the street, a progress bar with times, Previous, play/pause, Next, and the story's text in a card below. Its portrait slides and swipes between the walk's stories in the same way as the mini player's card, while the name, street, progress and text change with it. Swiping it down, its arrow or Back minimizes it to the mini player again. As in Spotify, the full player is a panel that slides up from the bottom of the screen over the map and the mini player, and slides down again to show them. It follows the finger while it's dragged, and settles open or closed when let go. The times are the recording's. Next plays the following story in the walk's list from its start, and on the newest it skips to the end of the story, so the next street you walk onto plays as soon as you reach it. Previous works as in Spotify: more than 3 seconds into a story it starts it again, and otherwise it plays the story before it from its start, back to the walk's first street, even one whose story never played. A story you go to plays even if the player was paused or it has played already. Pressing and holding the full player's progress bar thickens it, and dragging moves its dot, and the time under it, with the finger, while the story plays on from where it was. Letting go moves the story there, and the bar thins again, as slowly as it thickened. A tap on the bar jumps straight there. The mini player's progress line can't be dragged.
5. **Street tapped on the map** ([0007](adr/0007-teaser-from-anywhere-full-story-on-the-street.md)):
   - **5a, not walked:** a teaser (portrait, name, dates, intro), a lock note, and "Walk there to hear it · N min".
   - **5b, walked:** "In your collection · walked [date]", with **Listen** and **Read story** buttons.
   - For now, touching a street on the map does nothing: stories play only on a walk, so the mini player and Start a walk are never on the map together. Replaying the people you've already met may come later, from My Tel Aviv, and will be designed then.
6. **Person screen:** only for people you've unlocked, with an "In your collection" tick. The text credits the municipal street guide ([0018](adr/0018-content-sources-and-credits.md)), and the picture its author and licence ([0037](adr/0037-real-pictures-from-wikidata-and-commons.md)).
7. **My Tel Aviv:** a back arrow, the title and an ⓘ button that opens About, over what you've collected. A walk carries on while it's open.
   - Two counts side by side, each with how many there are to collect under it: the **stories heard** ("37", "of 1,851"), on pale light sea with the number in sea blue, and the **streets colored in** ("52", "of 1,930", the streets with a story), in the walked-street pink.
   - Under them, every story you've heard, newest first, in three columns of circles with the name under each: the story's picture, or its initials on light sea, as in the player. They're stories, not people, since many streets are named after months, words or places. A story told on several streets shows once. There are no cards for stories you haven't heard yet, so they stay a surprise, and tapping one does nothing for now; replaying stories will be designed later.
   - Before your first walk: the counts at 0, a dashed circle with the walking figure, **Your stories collect here**, and "Go on a walk, and each street's story you hear joins your collection."
   - Between the counts and the stories, a **Search your stories** field filters them by name as you type, ignoring case, accents, apostrophes and hyphens, so "ahad haam" finds Ahad Ha'am. It doesn't search street names. An × clears it, and the counts stay as totals. When nothing matches it says "No stories you've heard match “…”". There's no field before your first story.
   - Still to come: a **Places** tab beside the stories with each neighborhood's streets colored in, once the streets have neighborhoods.
8. **About:** reached only from the ⓘ on My Tel Aviv, so the map stays clear. One scrolling screen of white cards on sand:
   - A blue card with "Derech Agav" and "דרך אגב", and the version and build. No tagline.
   - **Made by Stuart:** why he made it, "free, with no ads", a pink **Support the app** button, and tonal **Send feedback** (an email to feedback@derechagav.com) and **Rate the app** buttons. Support doesn't go anywhere yet, and Rate the app stays disabled until the app is on Google Play.
   - **Stories:** where the stories are up to, with nothing to tap. During the first download, the same states as the map's card (downloading with a progress bar, waiting for Wi-Fi, offline), with "About 800 MB" and that walks start once they're all here. Then "1,819 stories on your phone" with a green tick, "Walks don't use mobile data. New recordings download by themselves." (the same whatever the Use mobile data switch says), and while an update downloads, "Updating, 3 of 4 new recordings", which play from the next walk. The app looks for updates on any connection, so on mobile data with the switch off it says "4 new recordings waiting for Wi-Fi". There's no "done" message after an update: the progress notification going is enough.
   - **Settings:** a single **Permissions** row that opens the app's page in Android's settings, for location and notifications. There's no auto-play switch, since a walk is auto-play, and no voice setting, since the stories are recorded. Under it, **Privacy**: your location and walked streets stay on your phone. It isn't a setting, but it belongs beside the permissions and matters more than the credits.
   - **Credits:** map data (© OpenStreetMap contributors, Open Database License, linking to OpenStreetMap's copyright page), the street stories (translated and adapted from the municipality's street guide), the narration (an AI voice, made with Google Gemini) and the pictures (from Wikimedia Commons, most in the public domain, the others credited under the picture). The map's own credit fades after a few seconds, which OpenStreetMap allows only because the full credit and licence are here.
   - **Open source:** a link to the source code on GitHub, and **Licenses**, which opens the libraries and the font (Rubik, SIL Open Font License) the app ships with, each with its version and license, and its license in full when tapped ([0038](adr/0038-list-open-source-licenses-with-the-aboutlibraries-plugin.md)).
   - Each link leaves the app, so its row ends in an "open in new" arrow.

### Removed from the design, and why

- **A "stories near you" panel on the map:** tapping street labels does the same job.
- **A paler pink for walked streets:** it was too subtle to see.

## Gamification

v1 has two mechanics: **colouring in the map** and **collecting the people**.

- Rewards arrive by audio or notification during a walk, so nobody needs to look at the phone.
- Out for now: themed walks or trails (maybe later) and "on this day" (later).
- Rejected: street-corner "connection" stories, leaderboards and daily streaks.

## Copy rules

- Location copy is plain and matter of fact ([0025](adr/0025-say-plainly-what-location-is-for.md)). The location banner says what allowing it does: "Allow precise location", "Show where you are on the map". The privacy promise, "Your location never leaves your phone", goes on the onboarding screen, not the banner.
- Show the Hebrew street name on the street-sign card, even in the English-only v1.
- Write the app's copy and content, including translations and stories, in American English ("color in the map"), to suit the widest range of English speakers.

## Money

The app is fully free, perhaps with a "buy me a coffee" link. Sponsorship by the municipality or tourism bodies is possible later. Freemium was considered and rejected.

## Later, not in v1

- Search, as a magnifier button that opens a search screen
- Themed walks
- "On this day"
- Hebrew text and narration
- iOS
- AR: first a portrait anchored in the street, then perhaps a walking companion

Other cities are unlikely.
