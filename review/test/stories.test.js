import assert from "node:assert/strict";
import { test } from "node:test";

import {
  duration,
  pictureUrl,
  recordingUrl,
  shown,
  storiesUrl,
} from "../public/stories.js";

const FILES = "https://files.derechagav.com";

const dizengoff = {
  id: 409,
  name: "Meir Dizengoff",
  text: "Dizengoff Street is named after Meir Dizengoff, the first mayor of Tel Aviv.",
  recording: { sha256: "ab12", seconds: 75.4 },
  picture: { key: "cd34", credit: { author: "Unknown", licence: "Public domain" } },
  streets: [1148],
};

const nordau = {
  id: 1027,
  name: "Max Nordau",
  text: "Max Nordau Boulevard is named after a Zionist leader.",
  recording: { sha256: "ef56", seconds: 9 },
  streets: [465],
};

test("the stories file is the one the manifest names, read through the site", () => {
  const manifest = { format: 3, stories: { sha256: "9f00" } };
  assert.equal(storiesUrl(manifest), "/files/app/stories/9f00.json");
});

test("recordings and pictures come from where the app gets them", () => {
  assert.equal(recordingUrl(dizengoff), `${FILES}/app/audio/ab12.mp3`);
  assert.equal(pictureUrl(dizengoff), `${FILES}/app/images/cd34.webp`);
  assert.equal(pictureUrl(nordau), null);
});

test("a recording's length reads as minutes and seconds", () => {
  assert.equal(duration(75.4), "1:15");
  assert.equal(duration(9), "0:09");
});

test("every story shows with no search", () => {
  assert.deepEqual(shown([dizengoff, nordau], { query: "", noPicture: false }), [dizengoff, nordau]);
});

test("search finds stories by name or text, whatever the case", () => {
  assert.deepEqual(shown([dizengoff, nordau], { query: "nordau", noPicture: false }), [nordau]);
  assert.deepEqual(shown([dizengoff, nordau], { query: "FIRST MAYOR", noPicture: false }), [dizengoff]);
});

test("search finds a story by its number", () => {
  assert.deepEqual(shown([dizengoff, nordau], { query: "1027", noPicture: false }), [nordau]);
});

test("the no picture filter shows only stories with no picture", () => {
  assert.deepEqual(shown([dizengoff, nordau], { query: "", noPicture: true }), [nordau]);
  assert.deepEqual(shown([dizengoff, nordau], { query: "dizengoff", noPicture: true }), []);
});

test("stories whose name has the query in it come before those whose text has", () => {
  const almonit = { ...nordau, id: 113, name: "Almonit", text: "Dizengoff refused the name." };
  assert.deepEqual(shown([almonit, dizengoff], { query: "dizengoff", noPicture: false }), [
    dizengoff,
    almonit,
  ]);
});
