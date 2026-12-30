// What the review site shows, kept apart from the page so it can be tested in Node.

// The page is on R2 beside what the app downloads, under review/, so it reads everything from its
// own site, from the same paths the app uses.

/** The manifest the app reads, which names the published stories file. */
export const MANIFEST = "/app/manifest/v5.json";

/** The stories file the manifest names. */
export function storiesUrl(manifest) {
  return `/app/stories/${manifest.stories.sha256}.json`;
}

/** The file of the story's recording that the app plays. */
export function recordingUrl(story) {
  return `/app/audio/${story.recording.sha256}.${story.recording.extension}`;
}

/** The story's image, or null if it has none. */
export function imageUrl(story) {
  return story.image ? `/app/images/${story.image.key}.webp` : null;
}

/**
 * The stories to show: those whose number, name or text has the query in it, and with no image
 * if asked. Those whose name has it come first.
 */
export function shown(stories, { query, noImage }) {
  const words = query.trim().toLowerCase();
  const candidates = stories.filter((story) => !noImage || !story.image);
  if (words === "") return candidates;
  const named = (story) => String(story.id) === words || story.name.toLowerCase().includes(words);
  return [
    ...candidates.filter(named),
    ...candidates.filter((story) => !named(story) && story.text.toLowerCase().includes(words)),
  ];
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
