// The review site's page: a list of the published stories, and the one picked shown beside it.

import {
  duration,
  EDITED,
  MANIFEST,
  neighbour,
  pictureUrl,
  recordingUrl,
  shown,
  sorted,
  storiesUrl,
} from "./stories.js";

const status = document.getElementById("status");
const list = document.getElementById("stories");
const search = document.getElementById("search");
const noPicture = document.getElementById("no-picture");
const sort = document.getElementById("sort");
const detail = document.getElementById("story");

let stories = [];
let edited = {};
let showing = [];
let picked = null;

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

function row(story) {
  const button = element("button");
  button.dataset.id = story.id;
  const url = pictureUrl(story);
  if (url) {
    const thumb = element("img", "thumb");
    thumb.src = url;
    thumb.alt = "";
    thumb.loading = "lazy";
    button.append(thumb);
  } else {
    button.append(element("span", "thumb"));
  }
  button.append(
    element("span", "row-name", story.name),
    element("span", "row-length", duration(story.recording.seconds)),
  );
  const item = element("li");
  item.append(button);
  return item;
}

function show(story) {
  const article = element("article");
  const url = pictureUrl(story);
  if (url) {
    const picture = element("img", "picture");
    picture.src = url;
    picture.alt = story.name;
    article.append(picture);
  } else {
    article.append(element("div", "picture no-picture", "No picture"));
  }
  const heading = element("h2", null, story.name);
  heading.append(element("span", "number", `#${story.id}`));
  article.append(heading);
  if (story.picture) {
    // A picture painted for the app has no credit, and a caption only if its scene needs one.
    const { caption, credit } = story.picture;
    const text = caption ?? [credit?.author, credit?.licence].filter(Boolean).join(", ");
    if (text) article.append(element("p", "credit", text));
  }
  if (edited[story.id]) {
    article.append(element("p", "credit", `Last changed ${changed(edited[story.id])}`));
  }
  const audio = element("audio");
  audio.controls = true;
  audio.preload = "metadata";
  audio.src = recordingUrl(story);
  article.append(audio, element("p", "text", story.text));
  detail.replaceChildren(article);
  detail.scrollTop = 0;
}

function pick(story) {
  if (!story) return;
  picked = story;
  for (const button of list.querySelectorAll("[aria-current]")) button.removeAttribute("aria-current");
  const button = list.querySelector(`[data-id="${story.id}"]`);
  button?.setAttribute("aria-current", "true");
  button?.scrollIntoView({ block: "nearest" });
  history.replaceState(null, "", `#${story.id}`);
  show(story);
}

function filter() {
  const query = search.value.trim();
  const found = shown(stories, { query, noPicture: noPicture.checked });
  // A search lists the stories whose name matches first, so it keeps its own order.
  showing = query ? found : sorted(found, sort.value, edited);
  const pictured = stories.filter((story) => story.picture).length;
  status.textContent =
    `${count(stories.length)} stories, ${count(pictured)} with a picture.` +
    (showing.length === stories.length ? "" : ` Showing ${count(showing.length)}.`);
  list.replaceChildren(...showing.map(row));
  if (picked) list.querySelector(`[data-id="${picked.id}"]`)?.setAttribute("aria-current", "true");
}

// Searching waits for a pause in typing, so the list isn't rebuilt on every key.
let typing;
search.addEventListener("input", () => {
  clearTimeout(typing);
  typing = setTimeout(filter, 200);
});
noPicture.addEventListener("change", filter);
sort.addEventListener("change", filter);

list.addEventListener("click", (event) => {
  const button = event.target.closest("button");
  if (button) pick(stories.find((story) => story.id === Number(button.dataset.id)));
});

document.addEventListener("keydown", (event) => {
  if (event.target === search || event.metaKey || event.ctrlKey || event.altKey) return;
  const step = { ArrowDown: 1, ArrowUp: -1 }[event.key];
  if (step) {
    event.preventDefault();
    pick(neighbour(showing, picked?.id, step));
  } else if (event.key === " " && picked) {
    event.preventDefault();
    const audio = detail.querySelector("audio");
    if (audio.paused) audio.play();
    else audio.pause();
  }
});

try {
  const manifest = await (await fetch(MANIFEST, { cache: "no-cache" })).json();
  stories = (await (await fetch(storiesUrl(manifest))).json()).stories;
  // Without the dates, the stories are still shown, in the order of their numbers.
  edited = await fetch(EDITED, { cache: "no-cache" })
    .then((response) => (response.ok ? response.json() : {}))
    .catch(() => ({}));
  filter();
  const fromLink = stories.find((story) => `#${story.id}` === location.hash);
  pick(fromLink ?? showing[0]);
} catch (error) {
  status.textContent = `Couldn't load the stories: ${error.message}`;
}
