/**
 * Offline copy of a voice other than the default one.
 *
 * The default voice is precached when the service worker installs. Any other
 * voice only reaches the worker's `loto-audio` cache through a plain
 * `fetch()`: an <audio> element sends Range requests, whose 206 answers are
 * not cacheable. So the page fetches the whole voice once, and the worker's
 * CacheFirst rule (vite.config.js) stores each clip on the way through.
 *
 * @module lib/voice-cache
 */
import {
  CLIP_NAMES,
  DEFAULT_VOICE,
  voiceClipUrl,
} from "#lib/audio-manifest.js";

const PARALLEL_FETCHES = 4;

/** Cancels the previous run, or its wait for a service worker. */
let run = new AbortController();

/**
 * Make `voiceId` playable offline. Safe to call on every start and every
 * voice change: clips already stored are skipped, and a newer call replaces
 * the older one. Never throws; an interrupted copy resumes on the next call.
 * @param {string} voiceId
 * @returns {Promise<void>}
 */
export async function cacheVoice(voiceId) {
  run.abort();
  run = new AbortController();
  const { signal } = run;
  if (voiceId === DEFAULT_VOICE) return;
  if (
    typeof navigator === "undefined" ||
    !("serviceWorker" in navigator) ||
    typeof caches === "undefined"
  )
    return;

  // Without a controlling worker (first visit) the fetches would bypass it
  // and store nothing.
  if (!navigator.serviceWorker.controller) {
    navigator.serviceWorker.addEventListener(
      "controllerchange",
      () => void cacheVoice(voiceId),
      { once: true, signal },
    );
    return;
  }

  const queue = CLIP_NAMES.map((name) => voiceClipUrl(voiceId, name));
  const worker = async () => {
    for (let url = queue.shift(); url; url = queue.shift()) {
      if (signal.aborted) return;
      if (await caches.match(url)) continue;
      if (signal.aborted) return;
      const response = await fetch(url);
      // Read to the end so the connection is free for the next clip.
      await response.arrayBuffer();
    }
  };
  try {
    await Promise.all(Array.from({ length: PARALLEL_FETCHES }, worker));
  } catch {
    // Offline or storage blocked: the other workers have nothing to gain.
    queue.length = 0;
  }
}
