// @vitest-environment happy-dom

import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  drawNext,
  loadMaster,
  masterState,
  saveMaster,
  startNewGame,
  undoLastCall,
} from "./master-store.svelte.js";

beforeEach(() => {
  localStorage.clear();
  masterState.called = [];
  masterState.remaining = [];
  masterState.roundId = 0;
  masterState.hydrated = false;
});

afterEach(() => {
  vi.useRealTimers();
});

describe("master-store", () => {
  it("starts empty", () => {
    expect(masterState.called).toEqual([]);
    expect(masterState.remaining).toEqual([]);
  });

  it("startNewGame fills remaining with 90 unique 1..90", () => {
    startNewGame();
    expect(masterState.called).toEqual([]);
    expect(masterState.remaining).toHaveLength(90);
    const set = new Set(masterState.remaining);
    expect(set.size).toBe(90);
    for (let n = 1; n <= 90; n++) expect(set.has(n)).toBe(true);
  });

  it("drawNext appends called and shifts remaining; returns drawn", () => {
    startNewGame();
    const first = masterState.remaining[0];
    const drawn = drawNext();
    expect(drawn).toBe(first);
    expect(masterState.called).toEqual([first]);
    expect(masterState.remaining).toHaveLength(89);
    expect(masterState.remaining.includes(first)).toBe(false);
  });

  it("drawNext returns null when exhausted", () => {
    startNewGame();
    for (let i = 0; i < 90; i++) drawNext();
    expect(drawNext()).toBeNull();
    expect(masterState.called).toHaveLength(90);
    expect(masterState.remaining).toEqual([]);
  });

  describe("undoLastCall", () => {
    const full = Array.from({ length: 90 }, (_, i) => i + 1);

    afterEach(() => {
      vi.restoreAllMocks();
    });

    it("takes back the last call and keeps the deck complete", () => {
      startNewGame();
      const first = drawNext();
      const second = drawNext();
      const id = masterState.roundId;
      expect(undoLastCall()).toBe(second);
      expect(masterState.called).toEqual([first]);
      expect(masterState.remaining).toHaveLength(89);
      expect(
        [...masterState.called, ...masterState.remaining].sort((a, b) => a - b),
      ).toEqual(full);
      expect(masterState.roundId).toBe(id);
    });

    it.each([
      [0, [9, 1, 2]],
      [0.5, [1, 9, 2]],
      [0.999, [1, 2, 9]],
    ])("puts the number at a random place (random = %s)", (random, deck) => {
      masterState.called = [9];
      masterState.remaining = [1, 2];
      vi.spyOn(Math, "random").mockReturnValue(random);
      undoLastCall();
      expect(masterState.remaining).toEqual(deck);
    });

    it("does nothing when no number was called", () => {
      expect(undoLastCall()).toBeNull();
      startNewGame();
      const { remaining, roundId } = masterState;
      expect(undoLastCall()).toBeNull();
      expect(masterState.remaining).toEqual(remaining);
      expect(masterState.roundId).toBe(roundId);
    });

    it("makes a finished round live again", () => {
      startNewGame();
      for (let i = 0; i < 90; i++) drawNext();
      const last = undoLastCall();
      expect(masterState.called).toHaveLength(89);
      expect(masterState.remaining).toEqual([last]);
      expect(drawNext()).toBe(last);
    });

    it("survives a save + load", () => {
      startNewGame();
      drawNext();
      drawNext();
      undoLastCall();
      const { called, remaining, roundId } = masterState;
      saveMaster();
      masterState.called = [];
      masterState.remaining = [];
      masterState.roundId = 0;
      loadMaster();
      expect(masterState.called).toEqual(called);
      expect(masterState.remaining).toEqual(remaining);
      expect(masterState.roundId).toBe(roundId);
    });
  });

  it("save + load round-trip preserves state", () => {
    startNewGame();
    drawNext();
    drawNext();
    const calledBefore = [...masterState.called];
    const remainingBefore = [...masterState.remaining];
    saveMaster();
    masterState.called = [];
    masterState.remaining = [];
    expect(masterState.called).toEqual([]);
    loadMaster();
    expect(masterState.called).toEqual(calledBefore);
    expect(masterState.remaining).toEqual(remainingBefore);
  });

  it("loadMaster ignores corrupt JSON", () => {
    localStorage.setItem("loto_master", "{not valid");
    loadMaster();
    expect(masterState.called).toEqual([]);
    expect(masterState.remaining).toEqual([]);
  });

  it("loadMaster ignores non-int range entries", () => {
    localStorage.setItem(
      "loto_master",
      JSON.stringify({ called: [1, 91], remaining: [] }),
    );
    loadMaster();
    expect(masterState.called).toEqual([]);
  });

  describe("roundId", () => {
    it("is 0 until a round starts and changes with every new round", () => {
      vi.useFakeTimers({ now: 1_000 });
      expect(masterState.roundId).toBe(0);
      startNewGame();
      expect(masterState.roundId).toBe(1_000);
      vi.advanceTimersByTime(5);
      startNewGame();
      expect(masterState.roundId).toBe(1_005);
    });

    it("stays the same across draws and a save + load", () => {
      startNewGame();
      const id = masterState.roundId;
      drawNext();
      saveMaster();
      masterState.roundId = 0;
      loadMaster();
      expect(masterState.roundId).toBe(id);
    });

    it.each([undefined, null, "12", -1, 1.5, 1e300])(
      "loads the round with id 0 when the saved id is %s",
      (roundId) => {
        startNewGame();
        drawNext();
        const { called, remaining } = masterState;
        localStorage.setItem(
          "loto_master",
          JSON.stringify({ called, remaining, roundId }),
        );
        masterState.called = [];
        loadMaster();
        expect(masterState.called).toEqual(called);
        expect(masterState.roundId).toBe(0);
      },
    );
  });

  describe("deck partition validation", () => {
    const full = Array.from({ length: 90 }, (_, i) => i + 1);

    /** @param {unknown} payload */
    function loadFrom(payload) {
      localStorage.setItem("loto_master", JSON.stringify(payload));
      loadMaster();
    }

    it("accepts a complete split of the 90-number deck", () => {
      loadFrom({ called: full.slice(0, 10), remaining: full.slice(10) });
      expect(masterState.called).toEqual(full.slice(0, 10));
      expect(masterState.remaining).toHaveLength(80);
    });

    it("accepts the empty pre-round state", () => {
      masterState.called = [3];
      masterState.remaining = [4];
      loadFrom({ called: [], remaining: [] });
      expect(masterState.called).toEqual([]);
      expect(masterState.remaining).toEqual([]);
    });

    it("rejects a short deck", () => {
      loadFrom({ called: [1, 2], remaining: [3, 4] });
      expect(masterState.called).toEqual([]);
      expect(masterState.remaining).toEqual([]);
    });

    it("rejects a number in both called and remaining", () => {
      // 90 entries, but 1 appears twice and 90 is missing.
      loadFrom({ called: [1], remaining: full.slice(0, 89) });
      expect(masterState.called).toEqual([]);
      expect(masterState.remaining).toEqual([]);
    });

    it("rejects duplicates inside called", () => {
      loadFrom({ called: [5, 5], remaining: full.filter((n) => n !== 5 && n !== 6) });
      expect(masterState.called).toEqual([]);
    });

    it("still marks the store hydrated after a rejected payload", () => {
      loadFrom({ called: [1, 2], remaining: [3] });
      expect(masterState.hydrated).toBe(true);
    });
  });

  it("loadMaster rejects payloads exceeding the size cap", () => {
    const big = "x".repeat(20_000);
    localStorage.setItem("loto_master", big);
    loadMaster();
    expect(masterState.called).toEqual([]);
  });

  describe("hydrated flag (reclaim-a-frozen-tab fix, H2)", () => {
    it("starts false and flips true after the first loadMaster()", () => {
      expect(masterState.hydrated).toBe(false);
      loadMaster();
      expect(masterState.hydrated).toBe(true);
    });

    it("flips true even when there is nothing to load", () => {
      // No localStorage entry at all — still counts as "a load happened",
      // so a consumer's save-effect gate (MasterPanel) is safe to write.
      loadMaster();
      expect(masterState.hydrated).toBe(true);
    });

    it("flips true even when the stored payload is corrupt", () => {
      localStorage.setItem("loto_master", "{not valid");
      loadMaster();
      expect(masterState.hydrated).toBe(true);
    });

    it("re-loading picks up a peer tab's newer writes instead of this tab's stale copy", () => {
      // Simulates the reclaim sequence: this tab drew a couple of numbers,
      // froze (its in-memory masterState is untouched but stale), a peer
      // tab drew more and persisted them, then this tab reclaims and must
      // re-read localStorage before anything re-saves.
      startNewGame();
      drawNext();
      drawNext();
      saveMaster();
      const staleCalled = [...masterState.called];
      const thirdDraw = masterState.remaining[0];

      // Peer tab: independently draws one more and persists.
      const peerCalled = [...staleCalled, thirdDraw];
      localStorage.setItem(
        "loto_master",
        JSON.stringify({
          called: peerCalled,
          remaining: masterState.remaining.slice(1),
        }),
      );

      // Reclaim: claimActiveTab()'s fix re-hydrates before re-enabling.
      loadMaster();
      expect(masterState.called).toEqual(peerCalled);
      expect(masterState.called).not.toEqual(staleCalled);
    });
  });
});
