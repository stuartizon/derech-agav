// What the review site shows, kept apart from the page so it can be tested in Node.

// Where the app downloads everything from. The page plays the recordings and shows the pictures
// straight from there, but reads the JSON files through the site's own /files/, which the site's
// Worker fetches from there, as a browser only lets a page read JSON from another site if that
// site allows it.
export const FILES = "https://files.derechagav.com";

/** The manifest the app reads, which names the published stories file. */
export const MANIFEST = "/files/app/manifest/v3.json";

/** The stories file the manifest names. */
export function storiesUrl(manifest) {
  return `/files/app/stories/${manifest.stories.sha256}.json`;
}

/** The story's recording. */
export function recordingUrl(story) {
  return `${FILES}/app/audio/${story.recording.sha256}.mp3`;
}

/** The story's picture, or null if it has none. */
export function pictureUrl(story) {
  return story.picture ? `${FILES}/app/images/${story.picture.key}.webp` : null;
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
