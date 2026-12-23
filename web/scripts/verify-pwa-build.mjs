#!/usr/bin/env node
/**
 * Build-time regression guard for the PWA layer.
 *
 * SvelteKit renders page HTML itself, so vite-plugin-pwa never injects its
 * own registration tag into the built HTML, and a plain grep on
 * `build/index.html` proves nothing either way. `+layout.svelte` registers
 * the service worker itself via a dynamically-imported `virtual:pwa-register`
 * chunk instead; this script asserts that wiring survived the build rather
 * than trusting a future refactor not to quietly drop it.
 *
 * Also asserts the audio precache manifest in `build/sw.js` is prefixed
 * with the SAME base path SvelteKit itself resolved for this build — a
 * mismatch here 404s every precached clip and fails the SW `install` event
 * on that origin (this exact bug shipped once already). The same goes for
 * the prerendered index page, which is also the navigation fallback: it is
 * precached at the base URL only if `sw.js` was generated after SvelteKit
 * prerendered (see `svelteKitPWA` in vite.config.js).
 *
 * Finally checks `build/index.html` itself: SvelteKit replaces only the first
 * occurrence of each `src/app.html` placeholder, so one written in a comment
 * swallows the real head tags and leaves the live one as visible text.
 *
 * The privacy page has to be readable without scripts and at one stable URL,
 * so its text, its title and its precache entry are checked too.
 *
 * Usage: run AFTER `npm run build` / `npm run build:gh` (see package.json's
 * `verify:pwa` script), with the same `BUILD_PROFILE`/`NEXT_BASE_PATH` env
 * the build used.
 */
import { existsSync, readdirSync, readFileSync, statSync } from "node:fs";
import { join } from "node:path";

import { resolveBase } from "../base-path.js";

const BUILD_DIR = "build";
let ok = true;

/** @param {string} msg */
function fail(msg) {
  console.error(`✗ ${msg}`);
  ok = false;
}

/** @param {string} dir */
function walkJsFiles(dir) {
  /** @type {string[]} */
  const files = [];
  for (const entry of readdirSync(dir)) {
    const full = join(dir, entry);
    if (statSync(full).isDirectory()) files.push(...walkJsFiles(full));
    else if (entry.endsWith(".js")) files.push(full);
  }
  return files;
}

// --- sw.js was actually generated ---------------------------------------
const swPath = join(BUILD_DIR, "sw.js");
let swSrc = "";
try {
  swSrc = readFileSync(swPath, "utf8");
} catch {
  fail(`${swPath} not found — did the PWA plugin run?`);
  process.exit(1);
}

// --- the layout's virtual:pwa-register import survived as its own chunk --
// Located through Vite's client manifest rather than by grepping chunk
// contents for "serviceWorker" + "sw.js" together: Rollup is free to split
// those strings across chunks, which would fail this gate with no real
// regression. The manifest names the chunk by its source id regardless.
const appDir = join(BUILD_DIR, "_app");
const jsFiles = walkJsFiles(appDir);
const CLIENT_MANIFEST = join(".svelte-kit", "output", "client", ".vite", "manifest.json");
/** @type {Record<string, { file: string, dynamicImports?: string[] }>} */
let clientManifest = {};
try {
  clientManifest = JSON.parse(readFileSync(CLIENT_MANIFEST, "utf8"));
} catch {
  fail(`${CLIENT_MANIFEST} not found or unreadable — run this right after the build.`);
}
const registerKey = Object.keys(clientManifest).find((k) =>
  k.endsWith("virtual:pwa-register"),
);
if (!registerKey) {
  fail(
    "The client build has no virtual:pwa-register chunk — the dynamic " +
      "import in +layout.svelte that registers the service worker is gone.",
  );
} else {
  const registerFile = join(BUILD_DIR, clientManifest[registerKey].file);
  if (!existsSync(registerFile)) {
    fail(`virtual:pwa-register chunk ${registerFile} is missing from ${BUILD_DIR}.`);
  }
  const importedBy = Object.values(clientManifest).some((entry) =>
    entry.dynamicImports?.includes(registerKey),
  );
  if (!importedBy) {
    fail("No client chunk dynamically imports virtual:pwa-register.");
  }
}
const base = resolveBase();
const swUrl = `${base}/sw.js`;
if (!jsFiles.some((f) => readFileSync(f, "utf8").includes(swUrl))) {
  fail(`No built JS under ${appDir} references "${swUrl}" — nothing registers it.`);
}

// --- precached audio entries carry the resolved base path ---------------
const audioUrls = [...swSrc.matchAll(/"([^"]*\/audio\/[^"]*\.mp3)"/g)].map(
  (m) => m[1],
);
if (audioUrls.length === 0) {
  fail(`${swPath} has no precached audio entries — expected the default voice's clips.`);
} else {
  const badUrls = audioUrls.filter((u) => !u.startsWith(`${base}/audio/`));
  if (badUrls.length > 0) {
    fail(
      `${badUrls.length}/${audioUrls.length} precached audio URL(s) don't ` +
        `start with "${base}/audio/" (resolved base "${base}") — e.g. "${badUrls[0]}". ` +
        "additionalManifestEntries and the sveltekit() paths.base in " +
        "vite.config.js have drifted apart again.",
    );
  }
}

// --- the app shell is precached at the base URL and serves navigations ---
const indexUrl = `${base}/`;
if (!swSrc.includes(`{url:"${indexUrl}",revision:`)) {
  fail(
    `${swPath} doesn't precache the index page at "${indexUrl}" — the service ` +
      "worker was generated before prerendering, or with the wrong base.",
  );
}
if (!swSrc.includes(`createHandlerBoundToURL("${indexUrl}")`)) {
  fail(`${swPath} doesn't route navigations to "${indexUrl}".`);
}

// --- the page's own HTML has its placeholders filled and its CSS linked ---
const indexPath = join(BUILD_DIR, "index.html");
if (!existsSync(indexPath)) {
  fail(`${indexPath} not found — was the index page prerendered?`);
} else {
  const html = readFileSync(indexPath, "utf8");
  const stylesheet = /<link\b[^>]*\brel=["']?stylesheet\b/i;
  const comments = html.match(/<!--[\s\S]*?-->/g) ?? [];
  if (html.includes("%sveltekit.")) {
    fail(`${indexPath} still contains a "%sveltekit." placeholder.`);
  }
  if (comments.some((c) => stylesheet.test(c))) {
    fail(`${indexPath} has its stylesheet link inside an HTML comment.`);
  } else if (!stylesheet.test(html)) {
    fail(`${indexPath} links no stylesheet.`);
  }
}

// --- the privacy page stands on its own, without the game's head -----------
const privacyPath = join(BUILD_DIR, "privacy.html");
if (!existsSync(privacyPath)) {
  fail(`${privacyPath} not found — was the privacy page prerendered?`);
} else {
  const html = readFileSync(privacyPath, "utf8");
  const titles = [...html.matchAll(/<title>([^<]*)<\/title>/g)].map((m) => m[1]);
  if (titles.join("|") !== "Chính sách quyền riêng tư - Lô tô") {
    fail(`${privacyPath} has the wrong title(s): ${titles.join(" | ")}`);
  }
  if (html.includes('id="splash"')) {
    fail(`${privacyPath} still has the splash, which only scripts remove.`);
  }
  for (const text of ["1. Tóm tắt", "1. Summary"]) {
    if (!html.includes(text)) {
      fail(`${privacyPath} doesn't contain "${text}" — is it server-rendered?`);
    }
  }
}
if (!swSrc.includes('{url:"privacy",revision:')) {
  fail(`${swPath} doesn't precache the privacy page at "privacy".`);
}
// The service worker fetches that URL while installing, and one 404 aborts the
// install. Firebase answers it only with this option on.
const { hosting } = JSON.parse(readFileSync("firebase.json", "utf8"));
if (hosting.cleanUrls !== true) {
  fail('firebase.json needs "cleanUrls": true to serve privacy.html at /privacy.');
}

if (!ok) process.exit(1);
console.log(
  `✓ PWA build check passed — base "${base}", ${jsFiles.length} client JS files, ` +
    `${audioUrls.length} precached audio entries.`,
);
