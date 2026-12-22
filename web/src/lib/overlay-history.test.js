// @vitest-environment happy-dom
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  _resetOverlayHistoryForTest,
  pushOverlay,
} from "./overlay-history.js";

/**
 * Stand-in for the session history. Like a browser's, and unlike happy-dom's,
 * `go()` lands later and counts from wherever the history is by then.
 * Index 0 is the page before the app, index 1 the app itself.
 */
let entries = /** @type {any[]} */ ([]);
let index = 0;

/** @param {number} delta */
function traverse(delta) {
  setTimeout(() => {
    index += delta;
    window.dispatchEvent(new Event("popstate"));
  }, 5);
}

/** The user's back gesture. */
function pressBack() {
  traverse(-1);
  vi.runAllTimers();
}

beforeEach(() => {
  vi.useFakeTimers();
  _resetOverlayHistoryForTest();
  entries = ["outside", "app"];
  index = 1;
  vi.spyOn(history, "go").mockImplementation((delta) => traverse(delta ?? 0));
  vi.spyOn(history, "pushState").mockImplementation((state) => {
    entries = [...entries.slice(0, index + 1), state];
    index++;
  });
});

afterEach(() => {
  vi.restoreAllMocks();
  vi.useRealTimers();
});

describe("overlay-history", () => {
  it("pushes one history entry per overlay", () => {
    pushOverlay(() => {});
    expect(index).toBe(2);
  });

  it("omits SvelteKit's history index so the router ignores the entry", () => {
    pushOverlay(() => {});
    // SvelteKit gates its popstate handler on this key; if we ever leak it,
    // back presses would trigger router navigation instead of closing a modal.
    expect(Object.keys(entries[index])).toEqual(["lotoOverlay"]);
  });

  it("closes the overlay on back", () => {
    const close = vi.fn();
    pushOverlay(close);
    pressBack();
    expect(close).toHaveBeenCalledTimes(1);
    expect(index).toBe(1);
  });

  it("programmatic close pops the sentinel without re-closing", () => {
    const close = vi.fn();
    const dispose = pushOverlay(close);
    dispose();
    vi.runAllTimers();
    expect(index).toBe(1);
    expect(close).not.toHaveBeenCalled();
  });

  it("closes nested overlays LIFO", () => {
    const closeA = vi.fn();
    const closeB = vi.fn();
    pushOverlay(closeA);
    pushOverlay(closeB);

    pressBack();
    expect(closeB).toHaveBeenCalledTimes(1);
    expect(closeA).not.toHaveBeenCalled();

    pressBack();
    expect(closeA).toHaveBeenCalledTimes(1);
    expect(index).toBe(1);
  });

  it("disposing a non-top overlay keeps the remaining one closable", () => {
    const closeA = vi.fn();
    const closeB = vi.fn();
    const disposeA = pushOverlay(closeA);
    pushOverlay(closeB);

    disposeA();
    vi.runAllTimers();
    expect(closeB).not.toHaveBeenCalled();
    expect(index).toBe(2);

    pressBack();
    expect(closeB).toHaveBeenCalledTimes(1);
    expect(closeA).not.toHaveBeenCalled();
    expect(index).toBe(1);
  });

  it("stays on the page when one overlay replaces another in one update", () => {
    const closeB = vi.fn();
    const disposeA = pushOverlay(() => {});
    disposeA();
    const disposeB = pushOverlay(closeB);
    vi.runAllTimers();
    expect(index).toBe(2);
    expect(closeB).not.toHaveBeenCalled();

    disposeB();
    vi.runAllTimers();
    expect(index).toBe(1);
  });

  it("waits for a traversal in flight before pushing the next overlay", () => {
    const closeB = vi.fn();
    const disposeA = pushOverlay(() => {});
    disposeA();
    vi.advanceTimersByTime(1); // go() called, popstate not here yet
    expect(history.go).toHaveBeenCalledTimes(1);
    pushOverlay(closeB);
    vi.runAllTimers();
    expect(index).toBe(2);
    expect(closeB).not.toHaveBeenCalled();

    pressBack();
    expect(closeB).toHaveBeenCalledTimes(1);
    expect(index).toBe(1);
  });

  it("disposing twice is harmless", () => {
    const dispose = pushOverlay(() => {});
    dispose();
    dispose();
    vi.runAllTimers();
    dispose();
    vi.runAllTimers();
    expect(index).toBe(1);
  });

  it("a back press after the overlay already closed is a no-op", () => {
    const close = vi.fn();
    const dispose = pushOverlay(close);
    dispose();
    vi.runAllTimers();
    expect(() => pressBack()).not.toThrow();
    expect(close).not.toHaveBeenCalled();
  });
});
