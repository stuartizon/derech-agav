import assert from "node:assert/strict";
import { test } from "node:test";

import {
  duration,
  neighbour,
  pictureUrl,
  recordingUrl,
  shown,
  sorted,
  storiesUrl,
} from "../public/stories.js";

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

test("the stories file is the one the manifest names", () => {
  const manifest = { format: 3, stories: { sha256: "9f00" } };
  assert.equal(storiesUrl(manifest), "/app/stories/9f00.json");
});

test("recordings and pictures come from the same paths as the app's", () => {
  assert.equal(recordingUrl(dizengoff), "/app/audio/ab12.mp3");
  assert.equal(pictureUrl(dizengoff), "/app/images/cd34.webp");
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

test("next and previous move through the stories shown, and stop at the ends", () => {
  const stories = [dizengoff, nordau];
  assert.equal(neighbour(stories, 409, 1), nordau);
  assert.equal(neighbour(stories, 1027, -1), dizengoff);
  assert.equal(neighbour(stories, 1027, 1), nordau);
  assert.equal(neighbour(stories, 409, -1), dizengoff);
});

test("next from a story no longer shown starts at the first", () => {
  assert.equal(neighbour([nordau], 409, 1), nordau);
  assert.equal(neighbour([], 409, 1), undefined);
});

test("stories sort newest change first, those with no date last, by number", () => {
  const av = { ...nordau, id: 1, name: "Av" };
  const edited = { 409: "2026-12-01T00:00:00Z", 1027: "2026-12-20T00:00:00Z" };
  assert.deepEqual(sorted([av, dizengoff, nordau], "edited", edited), [nordau, dizengoff, av]);
});

test("stories sort from A to Z by the name My Tel Aviv sorts them by", () => {
  const av = { ...nordau, id: 1, name: "Av", sort_name: "Av" };
  const meir = { ...dizengoff, sort_name: "Dizengoff, Meir" };
  const max = { ...nordau, sort_name: "Nordau, Max" };
  const zola = { ...nordau, id: 2, name: "Émile Zola", sort_name: "Zola, Émile" };
  const emigres = { ...nordau, id: 3, name: "Émigrés", sort_name: "Émigrés" };
  assert.deepEqual(sorted([zola, max, emigres, meir, av], "name", {}), [av, meir, emigres, max, zola]);
});

test("stories with no sort name, from an older stories file, sort by name", () => {
  const av = { ...nordau, id: 1, name: "Av" };
  assert.deepEqual(sorted([nordau, dizengoff, av], "name", {}), [av, nordau, dizengoff]);
});

test("stories sort by number", () => {
  assert.deepEqual(sorted([nordau, dizengoff], "number", {}), [dizengoff, nordau]);
});
