// The review site's Worker. Cloudflare serves the page's own files from public/ without it; it
// only answers /files/..., with the file of that name from files.derechagav.com, so the page can
// read the manifest and the stories file as if they were the site's own.

const FILES = "https://files.derechagav.com";

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname.startsWith("/files/")) {
      return fetch(FILES + url.pathname.slice("/files".length));
    }
    return env.ASSETS.fetch(request);
  },
};
