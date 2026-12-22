/**
 * Bundled-MP3 playback for Vietnamese number calls. No runtime TTS, no
 * API. Clips live under `static/audio/{voiceId}/{1..90,cho,kinh}.mp3`
 * and are picked by `settings.voice`.
 *
 * One draw can cause two announcements: the number, then what it did to the
 * player's card. The number is always heard first; at most one event clip
 * ("kinh" beats "chờ") follows it, and the next number replaces everything.
 * @module lib/voice
 */
import { voiceClipUrl } from "#lib/audio-manifest.js";
import { settings } from "#lib/settings-store.svelte.js";

/**
 * Silence at the end of every bundled clip, in seconds. An event clip starts
 * when the number's speech is over instead of waiting this out. The clips
 * carry about 0.76–0.88 s, so this never cuts a number short.
 */
const TRAILING_SILENCE_S = 0.75;

/**
 * Single reusable <audio> element, `.src` swapped per clip. iOS Safari
 * only allows programmatic `play()` on an element that was actually
 * play()'d inside a user gesture; auto-call plays clips from a
 * `setInterval` callback, which is never a gesture. A single element
 * unlocked once via `unlockAudio()` (called from the "Bắt đầu"/"Xổ số"
 * click) stays unlocked for the rest of the page's life, where one element
 * per clip would be silent on iOS under auto-call.
 * @type {HTMLAudioElement | null}
 */
let audio = null;

/** True once `unlockAudio()` has primed `audio` inside a user gesture. */
let unlocked = false;

/** @type {HTMLAudioElement | null} */
let activeClip = null;

/**
 * Identifies the running chain (number, then event); a mismatch = canceled.
 * @type {symbol | null}
 */
let activeToken = null;

/** @type {(() => void) | null} — resolver of the in-flight playClip promise */
let activeResolver = null;

/** @type {ReturnType<typeof setTimeout> | undefined} — fires at speech end */
let speechTimer;

/** @typedef {{ kind: "kinh" } | { kind: "cho", number: number }} VoiceEvent */

/** True while a number is being spoken, i.e. events have to queue. */
let numberSpeaking = false;

/** @type {VoiceEvent | null} — waits for the number's speech to end */
let queuedEvent = null;

/** True while the "kinh" clip itself is playing. */
let kinhPlaying = false;

function isBrowser() {
  return typeof window !== "undefined" && typeof Audio !== "undefined";
}

function getAudio() {
  if (!audio) {
    audio = new Audio();
    audio.preload = "auto";
  }
  return audio;
}

/**
 * Unlock the shared `<audio>` element for later programmatic playback on
 * iOS Safari. MUST be called synchronously from inside a real user
 * gesture (a click handler) — see the module doc comment on `audio`.
 * Idempotent and safe to call from every relevant click handler.
 */
export function unlockAudio() {
  if (!isBrowser() || unlocked) return;
  unlocked = true;
  const a = getAudio();
  const played = a.play();
  if (played && typeof played.then === "function") {
    // Pause only if no clip took the element over in the meantime —
    // a caller may start playback right after unlocking, in the same
    // gesture, and the priming promise must not cut that clip off.
    played.then(() => {
      if (activeClip !== a) a.pause();
    }).catch(() => {
      /* The priming play() itself may reject (e.g. no src yet) — that's
         fine, the attempt still happened synchronously inside the
         gesture, which is what iOS actually checks. */
    });
  } else {
    a.pause();
  }
}

/** @param {string} name — clip basename without extension */
function clipUrl(name) {
  return voiceClipUrl(settings.voice, name);
}

/**
 * Stop and reset the shared element. Kept as its own export (rather than
 * folded into `cancelPlayback`) so callers that change `settings.voice`
 * keep a stable "drop anything voice-specific" hook even though there is
 * only one element to reset.
 */
export function clearAudioCache() {
  cancelPlayback();
}

export function cancelPlayback() {
  if (!isBrowser()) return;
  clearTimeout(speechTimer);
  if (activeClip) {
    activeClip.onended = null;
    activeClip.onerror = null;
    activeClip.pause();
    activeClip.currentTime = 0;
  }
  activeClip = null;
  activeToken = null;
  numberSpeaking = false;
  queuedEvent = null;
  kinhPlaying = false;
  // Resolve any pending playClip promise so async chains exit cleanly
  // (the next await will see the token mismatch and short-circuit).
  if (activeResolver) {
    const r = activeResolver;
    activeResolver = null;
    r();
  }
}

/**
 * Play one clip; resolve when it ends, errors, or is canceled — or, with
 * `skipTail`, as soon as its speech is over while the silent tail plays on.
 * @param {string} url
 * @param {symbol} token — caller's session marker; mismatch = canceled
 * @param {{ skipTail?: boolean }} [options]
 * @returns {Promise<void>}
 */
function playClip(url, token, { skipTail = false } = {}) {
  return new Promise((resolve) => {
    if (!isBrowser() || activeToken !== token) return resolve();
    const a = getAudio();
    activeClip = a;
    activeResolver = resolve;
    // The play() of a clip that was replaced rejects (AbortError) after the
    // element already belongs to the next clip, so only the clip that still
    // owns the resolver may touch the handlers.
    const isCurrent = () => activeResolver === resolve;
    const release = () => {
      a.onended = null;
      a.onerror = null;
      if (activeClip === a) activeClip = null;
    };
    const done = () => {
      if (!isCurrent()) return;
      clearTimeout(speechTimer);
      release();
      activeResolver = null;
      resolve();
    };
    const awaitSpeechEnd = () => {
      if (!isCurrent()) return;
      // Paused by the system (a phone call): don't block the queue forever.
      if (a.paused) return done();
      const left = a.duration - TRAILING_SILENCE_S - a.currentTime;
      if (!Number.isFinite(left)) return; // unknown length: `ended` decides
      if (left > 0) {
        // Checked again on wake-up: buffering delays the clip, not the timer.
        speechTimer = setTimeout(awaitSpeechEnd, Math.max(left * 1000, 20));
        return;
      }
      a.onended = release;
      a.onerror = release;
      activeResolver = null;
      resolve();
    };
    a.onended = done;
    a.onerror = done;
    // Reassigning `.src` (even to the same URL) reloads and resets
    // playback to 0 — required because this element is reused across
    // every clip.
    a.src = url;
    a.play().then(skipTail ? awaitSpeechEnd : undefined, done);
  });
}

/**
 * @param {VoiceEvent} event
 * @param {symbol} token
 */
async function playEvent(event, token) {
  if (event.kind === "kinh") {
    kinhPlaying = true;
    await playClip(clipUrl("kinh"), token);
    if (activeToken === token) kinhPlaying = false;
    return;
  }
  // Suppress the trailing number in both mode — master is already
  // calling numbers aloud, so "Chờ 42" right after a "33" call confuses
  // listeners who can't tell which number is the active draw.
  const speakNumber =
    settings.voiceWaitingNumber && settings.mode !== "both";
  await playClip(clipUrl("cho"), token);
  if (speakNumber) await playClip(clipUrl(String(event.number)), token);
}

/**
 * Queue the event behind the number being spoken, or play it at once.
 * @param {VoiceEvent} event
 */
function announce(event) {
  if (!isBrowser()) return;
  if (event.kind === "cho" && (kinhPlaying || queuedEvent?.kind === "kinh"))
    return;
  if (numberSpeaking) {
    queuedEvent = event;
    return;
  }
  cancelPlayback();
  const token = Symbol(event.kind);
  activeToken = token;
  void playEvent(event, token);
}

/**
 * Call a number. Replaces whatever is playing or queued.
 * @param {number} n
 */
export function playNumber(n) {
  if (!isBrowser()) return;
  cancelPlayback();
  const token = Symbol("number");
  activeToken = token;
  numberSpeaking = true;
  (async () => {
    await playClip(clipUrl(String(n)), token, { skipTail: true });
    if (activeToken !== token) return;
    numberSpeaking = false;
    const event = queuedEvent;
    queuedEvent = null;
    if (event) await playEvent(event, token);
  })();
}

/**
 * Announce "Chờ". Dropped when a "Kinh" is queued or playing.
 * @param {number} n — the awaited number
 */
export function playWaiting(n) {
  announce({ kind: "cho", number: n });
}

/**
 * Announce "Kinh". It is heard in full even at the fastest auto-call speed,
 * because a completed row stops auto-call: no further number replaces it.
 */
export function playBingo() {
  announce({ kind: "kinh" });
}
