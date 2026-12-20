// What the review site shows, kept apart from the page so it can be tested in Node.

// Where the app downloads everything from, and the manifest that names the published stories.
export const FILES = "https://files.derechagav.com";
export const MANIFEST = `${FILES}/app/manifest/v3.json`;

/** The stories file the manifest names. */
export function storiesUrl(manifest) {
  return `${FILES}/app/stories/${manifest.stories.sha256}.json`;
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

/** The stories to show: those whose number, name or text has the query in it, and with no picture if asked. */
export function shown(stories, { query, noPicture }) {
  const words = query.trim().toLowerCase();
  return stories.filter(
    (story) =>
      (!noPicture || !story.picture) &&
      (words === "" ||
        String(story.id) === words ||
        story.name.toLowerCase().includes(words) ||
        story.text.toLowerCase().includes(words)),
  );
}
