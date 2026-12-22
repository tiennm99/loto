// @vitest-environment happy-dom
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { DEFAULT_VOICE, VOICES } from "./audio-manifest.js";
import { cacheVoice } from "./voice-cache.js";

const OTHER_VOICE = VOICES[1].id;

/** Stands in for the browser's Cache Storage plus the worker filling it. */
/** @type {Set<string>} */
let stored;
/** @type {import("vitest").Mock} */
let fetchMock;
let inFlight = 0;
let maxInFlight = 0;

/** @type {EventTarget & { controller: object | null }} */
let container;

beforeEach(() => {
  stored = new Set();
  inFlight = 0;
  maxInFlight = 0;
  container = Object.assign(new EventTarget(), { controller: {} });
  Object.defineProperty(navigator, "serviceWorker", {
    configurable: true,
    value: container,
  });
  vi.stubGlobal("caches", {
    match: async (/** @type {string} */ url) => (stored.has(url) ? {} : undefined),
  });
  fetchMock = vi.fn(async (/** @type {string} */ url) => {
    maxInFlight = Math.max(maxInFlight, ++inFlight);
    await new Promise((r) => setTimeout(r));
    inFlight--;
    stored.add(url);
    return { arrayBuffer: async () => new ArrayBuffer(0) };
  });
  vi.stubGlobal("fetch", fetchMock);
});

afterEach(async () => {
  await cacheVoice(DEFAULT_VOICE); // cancels anything left running
  Reflect.deleteProperty(navigator, "serviceWorker");
  vi.unstubAllGlobals();
});

describe("voice-cache", () => {
  it("fetches all 92 clips of the voice, four at a time, without Range", async () => {
    await cacheVoice(OTHER_VOICE);
    expect(stored.size).toBe(92);
    expect(fetchMock).toHaveBeenCalledTimes(92);
    expect(maxInFlight).toBe(4);
    for (const call of fetchMock.mock.calls) {
      expect(call).toHaveLength(1);
      expect(call[0]).toMatch(
        new RegExp(`audio/${OTHER_VOICE}/(\\d+|cho|kinh)\\.mp3$`),
      );
    }
  });

  it("skips clips that are already stored", async () => {
    await cacheVoice(OTHER_VOICE);
    const [first] = stored;
    stored.delete(first);
    fetchMock.mockClear();
    await cacheVoice(OTHER_VOICE);
    expect(fetchMock.mock.calls).toEqual([[first]]);
  });

  it("leaves the default voice to the precache", async () => {
    await cacheVoice(DEFAULT_VOICE);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("waits for a controlling worker", async () => {
    container.controller = null;
    await cacheVoice(OTHER_VOICE);
    expect(fetchMock).not.toHaveBeenCalled();
    container.controller = {};
    container.dispatchEvent(new Event("controllerchange"));
    await vi.waitFor(() => expect(stored.size).toBe(92));
  });

  it("going back to the default voice cancels the wait and the download", async () => {
    container.controller = null;
    await cacheVoice(OTHER_VOICE);
    await cacheVoice(DEFAULT_VOICE);
    container.controller = {};
    container.dispatchEvent(new Event("controllerchange"));
    await new Promise((r) => setTimeout(r, 5));
    expect(fetchMock).not.toHaveBeenCalled();

    const running = cacheVoice(OTHER_VOICE);
    await cacheVoice(DEFAULT_VOICE);
    await running;
    expect(fetchMock.mock.calls.length).toBeLessThanOrEqual(4);
  });

  it("stops quietly when the network is gone, and resumes on the next call", async () => {
    const online = fetchMock.getMockImplementation();
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));
    await expect(cacheVoice(OTHER_VOICE)).resolves.toBeUndefined();
    expect(fetchMock.mock.calls.length).toBeLessThanOrEqual(4);
    fetchMock.mockImplementation(/** @type {any} */ (online));
    await cacheVoice(OTHER_VOICE);
    expect(stored.size).toBe(92);
  });

  it("does nothing without service worker support", async () => {
    Reflect.deleteProperty(navigator, "serviceWorker");
    await cacheVoice(OTHER_VOICE);
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
