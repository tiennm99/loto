// @vitest-environment happy-dom
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

// Track every Audio instance the module constructs. voice.js keeps a single
// reusable <audio> element for the module's lifetime (one element, `.src`
// swapped per clip, so it stays iOS-unlocked across every subsequent
// play()), so this array should never grow past 1 within a test.
/** @type {any[]} */
let audios = [];

class FakeAudio {
  constructor() {
    this.src = "";
    this.preload = "";
    this.currentTime = 0;
    this.duration = NaN;
    this.onended = null;
    this.onerror = null;
    this.paused = true;
    audios.push(this);
  }
  play() {
    this.paused = false;
    return Promise.resolve();
  }
  pause() {
    this.paused = true;
  }
}

/** @type {typeof import("./voice.js")} */
let voice;
/** @type {typeof import("./settings-store.svelte.js").settings} */
let settings;

beforeEach(async () => {
  audios = [];
  vi.stubGlobal("Audio", /** @type {any} */ (FakeAudio));
  // voice.js keeps module-level singleton state (the shared element, the
  // unlock flag) by design — reset the module registry so each test gets
  // a fresh instance instead of reusing a prior test's primed element.
  vi.resetModules();
  ({ settings } = await import("./settings-store.svelte.js"));
  voice = await import("./voice.js");
  settings.voice = "test-voice";
  settings.voiceWaitingNumber = false;
  settings.mode = "player";
});

afterEach(() => {
  voice.cancelPlayback();
  vi.unstubAllGlobals();
});

describe("voice — playback cancellation", () => {
  it("cancelPlayback pauses and rewinds the active clip", () => {
    voice.playNumber(7);
    const a = audios[audios.length - 1];
    a.currentTime = 0.42;
    a.paused = false;
    voice.cancelPlayback();
    expect(a.paused).toBe(true);
    expect(a.currentTime).toBe(0);
    expect(a.onended).toBeNull();
    expect(a.onerror).toBeNull();
  });

  it("a second playNumber cancels the first and reuses the same element", () => {
    voice.playNumber(3);
    const a = audios[audios.length - 1];
    expect(a.src).toMatch(/\/3\.mp3$/);
    voice.playNumber(5);
    // Single shared element — src swapped in place, no 2nd
    // Audio instance constructed.
    expect(audios.length).toBe(1);
    expect(a.src).toMatch(/\/5\.mp3$/);
    expect(a.paused).toBe(false);
  });

  it("playWaiting plays only 'cho' when voiceWaitingNumber is off", async () => {
    settings.voiceWaitingNumber = false;
    voice.playWaiting(42);
    // Let the async chain schedule + start the cho clip.
    await Promise.resolve();
    expect(audios.length).toBe(1);
    expect(audios[0].src).toMatch(/\/cho\.mp3$/);
    audios[0].onended?.();
    await Promise.resolve();
    await Promise.resolve();
    // Number clip should NOT be queued — src stays on "cho".
    expect(audios.length).toBe(1);
    expect(audios[0].src).toMatch(/\/cho\.mp3$/);
  });

  it("playWaiting chains 'cho' → number when voiceWaitingNumber is on", async () => {
    settings.voiceWaitingNumber = true;
    voice.playWaiting(42);
    await Promise.resolve();
    expect(audios[0].src).toMatch(/\/cho\.mp3$/);
    audios[0].onended?.();
    await Promise.resolve();
    await Promise.resolve();
    expect(audios.length).toBe(1);
    expect(audios[0].src).toMatch(/\/42\.mp3$/);
  });

  it("playWaiting suppresses trailing number in both mode even when flag is on", async () => {
    settings.voiceWaitingNumber = true;
    settings.mode = "both";
    voice.playWaiting(42);
    await Promise.resolve();
    expect(audios[0].src).toMatch(/\/cho\.mp3$/);
    audios[0].onended?.();
    await Promise.resolve();
    await Promise.resolve();
    // Master is the announcer in both mode — overlapping "Chờ N" right
    // after a master call confuses listeners, so we drop it.
    expect(audios.length).toBe(1);
    expect(audios[0].src).toMatch(/\/cho\.mp3$/);
  });
});

describe("voice — iOS unlock", () => {
  it("unlockAudio primes the shared element exactly once", () => {
    voice.unlockAudio();
    expect(audios.length).toBe(1);
    const primed = audios[0];
    voice.unlockAudio();
    // Idempotent — no 2nd element created on a repeat call (e.g. both
    // "Bắt đầu" and a later "Xổ số" click in the same session).
    expect(audios.length).toBe(1);
    expect(audios[0]).toBe(primed);
  });

  it("playback after unlockAudio reuses the already-primed element", () => {
    voice.unlockAudio();
    const primed = audios[0];
    // Simulates auto-call's setInterval callback, which iOS does not
    // treat as a user gesture — playback must land on the element that
    // was unlocked earlier inside a real click, not a fresh one.
    voice.playNumber(9);
    expect(audios.length).toBe(1);
    expect(audios[0]).toBe(primed);
    expect(audios[0].src).toMatch(/\/9\.mp3$/);
  });

  it("the priming play() does not pause a clip started in the same gesture", async () => {
    // Player cell tap: unlockAudio() then playWaiting() in one click task.
    voice.unlockAudio();
    voice.playWaiting(5);
    // Let the priming play() promise settle.
    await Promise.resolve();
    await Promise.resolve();
    expect(audios.length).toBe(1);
    expect(audios[0].src).toMatch(/\/cho\.mp3$/);
    expect(audios[0].paused).toBe(false);
  });

  it("the priming play() pauses the element when nothing else started", async () => {
    voice.unlockAudio();
    await Promise.resolve();
    await Promise.resolve();
    expect(audios[0].paused).toBe(true);
  });
});

describe("voice — number, then event", () => {
  const CLIP_S = 1.75;
  const flush = async () => {
    for (let i = 0; i < 8; i++) await Promise.resolve();
  };
  /** Let `seconds` of playback pass on both the element and the timers. */
  const elapse = async (/** @type {number} */ seconds) => {
    audios[0].currentTime += seconds;
    vi.advanceTimersByTime(seconds * 1000);
    await flush();
  };
  /** End the current clip the way a browser does. */
  const endClip = async () => {
    audios[0].paused = true;
    audios[0].onended?.();
    await flush();
  };
  const playing = () => audios[0].src.replace(/^.*\/(\w+)\.mp3$/, "$1");

  /** Start a number whose clip length is known. */
  const callNumber = async (/** @type {number} */ n) => {
    voice.playNumber(n);
    audios[0].duration = CLIP_S;
    audios[0].currentTime = 0;
    await flush();
  };

  beforeEach(() => {
    vi.useFakeTimers();
    settings.mode = "both";
  });
  afterEach(() => {
    vi.useRealTimers();
  });

  it("an event waits for the number's speech, not for its silent tail", async () => {
    await callNumber(51);
    voice.playWaiting(70);
    await flush();
    expect(playing()).toBe("51");
    expect(audios[0].paused).toBe(false);
    await elapse(0.9);
    expect(playing()).toBe("51");
    await elapse(0.1);
    expect(playing()).toBe("cho");
    expect(audios[0].paused).toBe(false);
  });

  it("an event requested before the clip has loaded still waits", async () => {
    voice.playNumber(51);
    voice.playBingo();
    audios[0].duration = CLIP_S;
    await flush();
    expect(playing()).toBe("51");
    await elapse(1);
    expect(playing()).toBe("kinh");
  });

  it("a clip that buffers holds the event back until it is really over", async () => {
    await callNumber(51);
    voice.playBingo();
    vi.advanceTimersByTime(1000); // wall clock only: playback is stalled
    await flush();
    expect(playing()).toBe("51");
    await elapse(1);
    expect(playing()).toBe("kinh");
  });

  it("falls back to the end of the clip when its length is unknown", async () => {
    voice.playNumber(51);
    voice.playBingo();
    await flush();
    vi.advanceTimersByTime(5000);
    await flush();
    expect(playing()).toBe("51");
    await endClip();
    expect(playing()).toBe("kinh");
  });

  it("kinh beats chờ in either order, and only one event follows", async () => {
    for (const order of [["cho", "kinh"], ["kinh", "cho"]]) {
      await callNumber(51);
      for (const e of order) {
        if (e === "cho") voice.playWaiting(70);
        else voice.playBingo();
      }
      await elapse(1);
      expect(playing()).toBe("kinh");
      await endClip();
      expect(playing()).toBe("kinh");
      expect(audios[0].paused).toBe(true);
    }
  });

  it("chờ does not cut off a kinh that is already playing", async () => {
    voice.playBingo();
    await flush();
    voice.playWaiting(70);
    await flush();
    expect(playing()).toBe("kinh");
    await endClip();
    voice.playWaiting(70);
    await flush();
    expect(playing()).toBe("cho");
  });

  it("the next number cancels the number and its queued event", async () => {
    await callNumber(51);
    voice.playBingo();
    await elapse(0.5);
    await callNumber(12);
    expect(playing()).toBe("12");
    await elapse(1);
    await endClip();
    expect(playing()).toBe("12");
  });

  it("the next number cancels an event that is playing", async () => {
    await callNumber(51);
    voice.playWaiting(70);
    await elapse(1);
    expect(playing()).toBe("cho");
    await callNumber(12);
    expect(playing()).toBe("12");
    expect(audios[0].paused).toBe(false);
  });

  it("an event during the silent tail plays at once", async () => {
    await callNumber(51);
    await elapse(1.1);
    voice.playBingo();
    await flush();
    expect(playing()).toBe("kinh");
  });

  it("cancelPlayback drops the queued event", async () => {
    await callNumber(51);
    voice.playBingo();
    voice.cancelPlayback();
    await elapse(3);
    expect(playing()).toBe("51");
    expect(audios[0].paused).toBe(true);
  });

  it("a number that cannot play does not swallow its event", async () => {
    voice.playNumber(51);
    voice.playBingo();
    audios[0].onerror?.();
    await flush();
    expect(playing()).toBe("kinh");
  });

  it("a number paused by the system does not block the event", async () => {
    await callNumber(51);
    voice.playBingo();
    audios[0].pause();
    await elapse(1);
    expect(playing()).toBe("kinh");
  });

  it("the late rejection of a replaced clip leaves the new clip alone", async () => {
    /** @type {(e: Error) => void} */
    let rejectFirst = () => {};
    voice.unlockAudio();
    audios[0].play = () =>
      new Promise((_, reject) => {
        rejectFirst = reject;
      });
    voice.playNumber(51);
    delete audios[0].play;
    await callNumber(12);
    rejectFirst(new Error("AbortError"));
    await flush();
    voice.playBingo();
    await flush();
    expect(playing()).toBe("12");
    await elapse(1);
    expect(playing()).toBe("kinh");
  });
});
