// What the review site shows, kept apart from the page so it can be tested in Node.

// The page is on R2 beside what the app downloads, under review/, so it reads everything from its
// own site, from the same paths the app uses.

/** The manifest the app reads, which names the published stories file. */
export const MANIFEST = "/app/manifest/v3.json";

/** The stories file the manifest names. */
export function storiesUrl(manifest) {
  return `/app/stories/${manifest.stories.sha256}.json`;
}

/** The story's recording. */
export function recordingUrl(story) {
  return `/app/audio/${story.recording.sha256}.mp3`;
}

/** The story's picture, or null if it has none. */
export function pictureUrl(story) {
  return story.picture ? `/app/images/${story.picture.key}.webp` : null;
}

/** A length in seconds as minutes and seconds, such as 1:15. */
export function duration(seconds) {
  const whole = Math.round(seconds);
  return `${Math.floor(whole / 60)}:${String(whole % 60).padStart(2, "0")}`;
}

/**
 * The stories to show: those whose number, name or text has the query in it, and with no picture
 * if asked. Those whose name has it come first.
 */
export function shown(stories, { query, noPicture }) {
  const words = query.trim().toLowerCase();
  const candidates = stories.filter((story) => !noPicture || !story.picture);
  if (words === "") return candidates;
  const named = (story) => String(story.id) === words || story.name.toLowerCase().includes(words);
  return [
    ...candidates.filter(named),
    ...candidates.filter((story) => !named(story) && story.text.toLowerCase().includes(words)),
  ];
}

/**
 * The story [step] places from the one with this [id] among [stories], staying at the first or
 * last. From a story that isn't among them, the first.
 */
export function neighbour(stories, id, step) {
  const at = stories.findIndex((story) => story.id === id);
  if (at === -1) return stories[0];
  return stories[Math.min(Math.max(at + step, 0), stories.length - 1)];
}

/** When the review site's dates file says each story last changed, by ID. */
export const EDITED = "/review/edited.json";

/**
 * The stories in the order picked: by when they last changed, newest first, with those of
 * unknown date last; from A to Z, by the name My Tel Aviv sorts them by, such as "Dizengoff, Meir",
 * whatever their case or accents, or by name in an older stories file with none; or by number.
 */
export function sorted(stories, by, edited) {
  const byNumber = (a, b) => a.id - b.id;
  const compare = {
    number: byNumber,
    name: (a, b) =>
      (a.sort_name ?? a.name).localeCompare(b.sort_name ?? b.name, "en", { sensitivity: "base" }) ||
      byNumber(a, b),
    edited: (a, b) =>
      (edited[b.id] ?? "").localeCompare(edited[a.id] ?? "") || byNumber(a, b),
  }[by];
  return [...stories].sort(compare);
}
