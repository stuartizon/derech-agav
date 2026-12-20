// The review site's page: loads the published stories and shows a card for each.

import { duration, MANIFEST, pictureUrl, recordingUrl, shown, storiesUrl } from "./stories.js";

const status = document.getElementById("status");
const list = document.getElementById("stories");
const search = document.getElementById("search");
const noPicture = document.getElementById("no-picture");

let stories = [];

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

function card(story) {
  const article = element("article");
  const url = pictureUrl(story);
  if (url) {
    const picture = element("img", "picture");
    picture.src = url;
    picture.alt = story.name;
    picture.loading = "lazy";
    article.append(picture);
  } else {
    article.append(element("div", "picture no-picture", "No picture"));
  }

  const details = element("div");
  const heading = element("h2", null, story.name);
  heading.append(element("span", "number", `#${story.id}`));
  details.append(heading);
  if (story.picture) {
    const { author, licence } = story.picture.credit;
    details.append(element("p", "credit", `Picture: ${[author, licence].filter(Boolean).join(", ")}`));
  }
  const audio = element("audio");
  audio.controls = true;
  audio.preload = "none";
  audio.src = recordingUrl(story);
  details.append(audio, element("p", "credit", duration(story.recording.seconds)));
  article.append(details, element("p", "text", story.text));
  return article;
}

function count(number) {
  return number.toLocaleString("en-US");
}

function render() {
  const showing = shown(stories, { query: search.value, noPicture: noPicture.checked });
  const pictured = stories.filter((story) => story.picture).length;
  status.textContent =
    `${count(stories.length)} stories, ${count(pictured)} with a picture.` +
    (showing.length === stories.length ? "" : ` Showing ${count(showing.length)}.`);
  list.replaceChildren(...showing.map(card));
}

// Only one recording plays at a time.
list.addEventListener(
  "play",
  (event) => {
    for (const audio of list.querySelectorAll("audio")) {
      if (audio !== event.target) audio.pause();
    }
  },
  true,
);
search.addEventListener("input", render);
noPicture.addEventListener("change", render);

try {
  const manifest = await (await fetch(MANIFEST, { cache: "no-cache" })).json();
  stories = (await (await fetch(storiesUrl(manifest))).json()).stories;
  render();
} catch (error) {
  status.textContent = `Couldn't load the stories: ${error.message}`;
}
