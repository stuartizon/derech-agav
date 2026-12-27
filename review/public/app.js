// The review site's page: a grid of the published stories, and a player for the one picked to hear.

import {
  duration,
  EDITED,
  MANIFEST,
  pictureUrl,
  recordingUrl,
  shown,
  sorted,
  storiesUrl,
} from "./stories.js";

const status = document.getElementById("status");
const grid = document.getElementById("stories");
const search = document.getElementById("search");
const noPicture = document.getElementById("no-picture");
const sort = document.getElementById("sort");
const player = document.getElementById("player");
const playerName = document.getElementById("player-name");
const audio = document.getElementById("audio");

let stories = [];
let edited = {};
let playing = null;

// Each story's card, by ID. They're made once and moved around, so an open text stays open.
const cards = new Map();

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

function count(number) {
  return number.toLocaleString("en-US");
}

// When a story last changed, in Israel, such as 20 Dec 2026, 23:58.
function changed(date) {
  return new Date(date).toLocaleString("en-GB", {
    timeZone: "Asia/Jerusalem",
    dateStyle: "medium",
    timeStyle: "short",
  });
}

function picture(story) {
  const url = pictureUrl(story);
  if (!url) return element("div", "picture no-picture", "No picture");
  const image = element("img", "picture");
  image.loading = "lazy";
  image.src = url;
  image.alt = "";
  return image;
}

function about(story) {
  const details = element("details");
  details.append(element("summary", null, "Text"));
  if (story.picture) {
    // A picture painted for the app has no credit, and a caption only if its scene needs one.
    const { caption, credit } = story.picture;
    const text = caption ?? [credit?.author, credit?.licence].filter(Boolean).join(", ");
    if (text) details.append(element("p", "note", text));
  }
  if (edited[story.id]) {
    details.append(element("p", "note", `Last changed ${changed(edited[story.id])}`));
  }
  details.append(element("p", "text", story.text));
  return details;
}

function card(story) {
  const item = element("li", "card");
  item.id = story.id;
  const number = element("a", "number", `#${story.id}`);
  number.href = `#${story.id}`;
  const name = element("div", "name");
  name.append(element("h2", null, story.name), number);
  const play = element("button", "play");
  play.setAttribute("aria-label", `Play ${story.name}`);
  play.addEventListener("click", () => toggle(story));
  const listen = element("div", "listen");
  listen.append(play, element("span", null, duration(story.recording.seconds)));
  const heading = element("div", "heading");
  heading.append(name, listen);
  item.append(picture(story), heading, about(story));
  return item;
}

function toggle(story) {
  if (playing !== story) {
    if (playing) showPlaying(false);
    playing = story;
    playerName.textContent = story.name;
    player.hidden = false;
    audio.src = recordingUrl(story);
  } else if (!audio.paused) {
    audio.pause();
    return;
  }
  // Starting another story before this one has loaded interrupts it, which isn't a problem.
  audio.play().catch((error) => {
    if (error.name === "AbortError") return;
    playerName.textContent = `Couldn't play ${story.name}`;
    showPlaying(false);
  });
}

// Turns the playing story's button into a pause button, or back.
function showPlaying(on) {
  const item = cards.get(playing.id);
  item.classList.toggle("playing", on);
  item.querySelector(".play").setAttribute("aria-label", `${on ? "Pause" : "Play"} ${playing.name}`);
}

audio.addEventListener("play", () => showPlaying(true));
audio.addEventListener("pause", () => showPlaying(false));

function filter() {
  const query = search.value.trim();
  const found = shown(stories, { query, noPicture: noPicture.checked });
  // A search shows the stories whose name matches first, so it keeps its own order.
  const showing = query ? found : sorted(found, sort.value, edited);
  const pictured = stories.filter((story) => story.picture).length;
  status.textContent =
    `${count(stories.length)} stories, ${count(pictured)} with a picture.` +
    (showing.length === stories.length ? "" : ` Showing ${count(showing.length)}.`);
  grid.replaceChildren(...showing.map((story) => cards.get(story.id)));
}

// Searching waits for a pause in typing, so the grid isn't rebuilt on every key.
let typing;
search.addEventListener("input", () => {
  clearTimeout(typing);
  typing = setTimeout(filter, 200);
});
noPicture.addEventListener("change", filter);
sort.addEventListener("change", filter);

try {
  const manifest = await (await fetch(MANIFEST, { cache: "no-cache" })).json();
  stories = (await (await fetch(storiesUrl(manifest))).json()).stories;
  // Without the dates, the stories are still shown, in the order of their numbers.
  edited = await fetch(EDITED, { cache: "no-cache" })
    .then((response) => (response.ok ? response.json() : {}))
    .catch(() => ({}));
  for (const story of stories) cards.set(story.id, card(story));
  filter();
  // The browser looked for the story in the link before the stories were here, so ask it again.
  if (location.hash) location.replace(location.hash);
} catch (error) {
  status.textContent = `Couldn't load the stories: ${error.message}`;
}
