/**
 * Voice manifest produced by `scripts/generate-audio.py`. Imported as a
 * static asset so Vite bakes it into the bundle — no runtime fetch.
 * @module lib/audio-manifest
 */
import { asset } from "$app/paths";
import manifest from "../../static/audio/manifest.json";

/**
 * @typedef {Object} VoiceEntry
 * @property {string} id          — folder slug (e.g. "hoai-my")
 * @property {string} edgeName    — original edge-tts ShortName
 * @property {string} label       — display label
 * @property {string} gender
 */

/** @type {VoiceEntry[]} */
export const VOICES = manifest.voices;

/** Set of valid voice ids for fast membership checks. */
export const VOICE_IDS = new Set(VOICES.map((v) => v.id));

/** First entry is the default — the script writes them in edge-tts order. */
export const DEFAULT_VOICE = VOICES[0]?.id ?? "hoai-my";

/** Basenames of the clips every voice folder holds. */
export const CLIP_NAMES = Object.freeze([
  ...Array.from({ length: 90 }, (_, i) => String(i + 1)),
  "cho",
  "kinh",
]);

/**
 * Base-path-safe URL of one clip.
 * @param {string} voiceId
 * @param {string} name — clip basename without extension
 */
export function voiceClipUrl(voiceId, name) {
  // Voice ids are allowlist-validated and names are internal-only, but
  // encode anyway as defense-in-depth in case either ever escapes.
  // `asset()` is typed against the literal file list in /static, which a
  // runtime-composed path can't match, hence the cast.
  const file = `audio/${encodeURIComponent(voiceId)}/${encodeURIComponent(name)}.mp3`;
  return asset(/** @type {Parameters<typeof asset>[0]} */ (file));
}
