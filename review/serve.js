// Serves the review site on http://localhost:8000/review/index.html, as it is on R2, for trying
// changes before they're merged. Everything else, such as the manifest, the stories file, the
// recordings and the pictures, is fetched from files.derechagav.com, so it shows the live stories.

import { readFile } from "node:fs/promises";
import { createServer } from "node:http";
import { extname, join } from "node:path";

const FILES = "https://files.derechagav.com";
const PORT = 8000;
const TYPES = { ".html": "text/html", ".css": "text/css", ".js": "text/javascript" };

createServer(async (request, response) => {
  const path = new URL(request.url, "http://localhost").pathname;
  if (path.startsWith("/review/")) {
    try {
      const file = await readFile(join(import.meta.dirname, "public", path.slice("/review/".length)));
      response.writeHead(200, { "content-type": TYPES[extname(path)] ?? "application/octet-stream" });
      response.end(file);
    } catch {
      response.writeHead(404).end();
    }
    return;
  }
  const upstream = await fetch(FILES + path);
  response.writeHead(upstream.status, {
    "content-type": upstream.headers.get("content-type") ?? "application/octet-stream",
  });
  response.end(Buffer.from(await upstream.arrayBuffer()));
}).listen(PORT, () => console.log(`Serving http://localhost:${PORT}/review/index.html`));
