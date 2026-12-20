// Vite's dev server, for trying the review site on your own computer with `npm start`. It serves
// public/ under /review/, as on R2, and fetches everything else the page asks for, such as the
// manifest, the stories file, the recordings, the pictures and when each story last changed, from
// files.derechagav.com, so it shows the live stories. Nothing is built: R2 gets public/ as it is.

export default {
  root: "public",
  base: "/review/",
  server: {
    port: 8000,
    proxy: {
      "/app": { target: "https://files.derechagav.com", changeOrigin: true },
      "/review/edited.json": { target: "https://files.derechagav.com", changeOrigin: true },
    },
  },
};
