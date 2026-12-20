import assert from "node:assert/strict";
import { afterEach, test } from "node:test";

import worker from "../src/worker.js";

const realFetch = globalThis.fetch;
afterEach(() => {
  globalThis.fetch = realFetch;
});

const assets = { fetch: async () => new Response("asset") };

test("files under /files/ come from files.derechagav.com", async () => {
  globalThis.fetch = async (url) => new Response(`fetched ${url}`);
  const response = await worker.fetch(
    new Request("https://review.derechagav.com/files/app/manifest/v3.json"),
    { ASSETS: assets },
  );
  assert.equal(await response.text(), "fetched https://files.derechagav.com/app/manifest/v3.json");
});

test("everything else is the site's own files", async () => {
  const response = await worker.fetch(new Request("https://review.derechagav.com/app.js"), {
    ASSETS: assets,
  });
  assert.equal(await response.text(), "asset");
});
