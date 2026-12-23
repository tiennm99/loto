// @vitest-environment happy-dom

import { describe, expect, it } from "vitest";
import {
  applyMasterCalls,
  checkCardRound,
  findUndoneCalls,
  followCalls,
  freshCardRound,
} from "./player-auto-cross.js";
import { createRowTrackers, detectRowEvents } from "./row-events.js";

/** @param {number} num */
function gridWith(num) {
  // 9x9 grid with `num` placed at (0,0) and zeros elsewhere — sufficient
  // for unit testing applyMasterCalls's flip path.
  const g = Array.from({ length: 9 }, () => new Array(9).fill(0));
  g[0][0] = num;
  return g;
}

function emptyCrossed() {
  return Array.from({ length: 9 }, () => new Array(9).fill(false));
}

describe("applyMasterCalls", () => {
  it("no-op when called[] is empty", () => {
    const grid = gridWith(7);
    const r = applyMasterCalls({
      grid,
      crossed: emptyCrossed(),
      called: [],
      lastHandledIndex: 0,
      manualUnticks: new Set(),
      mode: "both",
    });
    expect(r.changed).toBe(false);
    expect(r.lastHandledIndex).toBe(0);
  });

  it("no-op when cursor at length", () => {
    const r = applyMasterCalls({
      grid: gridWith(7),
      crossed: emptyCrossed(),
      called: [7],
      lastHandledIndex: 1,
      manualUnticks: new Set(),
      mode: "both",
    });
    expect(r.changed).toBe(false);
    expect(r.lastHandledIndex).toBe(1);
  });

  it("mode=player advances cursor without flipping", () => {
    const r = applyMasterCalls({
      grid: gridWith(7),
      crossed: emptyCrossed(),
      called: [7, 8, 9],
      lastHandledIndex: 0,
      manualUnticks: new Set(),
      mode: "player",
    });
    expect(r.changed).toBe(false);
    expect(r.lastHandledIndex).toBe(3);
    expect(r.crossed[0][0]).toBe(false);
  });

  it("mode=both crosses uncrossed cell on match", () => {
    const r = applyMasterCalls({
      grid: gridWith(7),
      crossed: emptyCrossed(),
      called: [7],
      lastHandledIndex: 0,
      manualUnticks: new Set(),
      mode: "both",
    });
    expect(r.changed).toBe(true);
    expect(r.lastHandledIndex).toBe(1);
    expect(r.crossed[0][0]).toBe(true);
  });

  it("mode=both replays full back-history when cursor=0", () => {
    const grid = Array.from({ length: 9 }, () => new Array(9).fill(0));
    grid[0][0] = 5;
    grid[1][1] = 12;
    grid[2][2] = 88;
    const r = applyMasterCalls({
      grid,
      crossed: emptyCrossed(),
      called: [5, 12, 88, 99 /* off-board */],
      lastHandledIndex: 0,
      manualUnticks: new Set(),
      mode: "both",
    });
    expect(r.changed).toBe(true);
    expect(r.lastHandledIndex).toBe(4);
    expect(r.crossed[0][0]).toBe(true);
    expect(r.crossed[1][1]).toBe(true);
    expect(r.crossed[2][2]).toBe(true);
  });

  it("manualUnticks numbers are skipped", () => {
    const r = applyMasterCalls({
      grid: gridWith(7),
      crossed: emptyCrossed(),
      called: [7],
      lastHandledIndex: 0,
      manualUnticks: new Set([7]),
      mode: "both",
    });
    expect(r.changed).toBe(false);
    expect(r.lastHandledIndex).toBe(1);
    expect(r.crossed[0][0]).toBe(false);
  });

  it("grid=null no-ops in both mode (still advances cursor)", () => {
    const r = applyMasterCalls({
      grid: null,
      crossed: [],
      called: [7],
      lastHandledIndex: 0,
      manualUnticks: new Set(),
      mode: "both",
    });
    expect(r.changed).toBe(false);
    expect(r.lastHandledIndex).toBe(1);
  });

  it("returns same crossed reference when no flip happens", () => {
    const crossed = emptyCrossed();
    const r = applyMasterCalls({
      grid: gridWith(7),
      crossed,
      called: [99 /* not on grid */],
      lastHandledIndex: 0,
      manualUnticks: new Set(),
      mode: "both",
    });
    expect(r.changed).toBe(false);
    expect(r.crossed).toBe(crossed);
  });
});

describe("checkCardRound", () => {
  const base = {
    mode: /** @type {const} */ ("both"),
    roundId: 200,
    cardRound: 200,
    calledCount: 5,
    prevCalledCount: 4,
    prevRoundId: 200,
  };

  it("keeps the marks within the same round", () => {
    expect(checkCardRound(base)).toBe("keep");
  });

  it("resets a card that was synced to another round", () => {
    expect(checkCardRound({ ...base, cardRound: 100 })).toBe("reset");
  });

  it("resets when the caller has not drawn yet in the new round", () => {
    expect(
      checkCardRound({
        ...base,
        cardRound: 100,
        calledCount: 0,
        prevCalledCount: 0,
      }),
    ).toBe("reset");
  });

  it("adopts the round without clearing when the card has none", () => {
    expect(checkCardRound({ ...base, cardRound: 0 })).toBe("adopt");
  });

  it("keeps the marks when the caller's round is unknown", () => {
    expect(checkCardRound({ ...base, roundId: 0, cardRound: 100 })).toBe(
      "keep",
    );
  });

  it("resets when a new round empties the list, even without a card round", () => {
    expect(
      checkCardRound({
        ...base,
        cardRound: 0,
        calledCount: 0,
        prevRoundId: 0,
      }),
    ).toBe("reset");
  });

  it("keeps the marks when the only call of the round is taken back", () => {
    for (const roundId of [0, 200]) {
      expect(
        checkCardRound({
          ...base,
          roundId,
          cardRound: roundId,
          prevRoundId: roundId,
          calledCount: 0,
          prevCalledCount: 1,
        }),
      ).toBe("keep");
    }
  });

  it("never touches the card outside both mode", () => {
    for (const mode of /** @type {const} */ (["player", "master"])) {
      expect(
        checkCardRound({ ...base, mode, cardRound: 100, calledCount: 0 }),
      ).toBe("keep");
    }
  });
});

describe("freshCardRound", () => {
  it("ties a card made in both mode to the caller's round", () => {
    expect(freshCardRound("both", 200)).toBe(200);
  });

  it("has a card made in player mode adopt, not lose its marks to, a later round", () => {
    const cardRound = freshCardRound("player", 200);
    expect(
      checkCardRound({
        mode: "both",
        roundId: 300,
        cardRound,
        calledCount: 5,
        prevCalledCount: 5,
        prevRoundId: 300,
      }),
    ).toBe("adopt");
  });
});

describe("taking back a call", () => {
  it("finds the calls that are gone from the same round", () => {
    const args = { roundId: 200, prevRoundId: 200, prevCalled: [5, 12] };
    expect(findUndoneCalls({ ...args, called: [5] })).toEqual([12]);
    expect(findUndoneCalls({ ...args, called: [5, 12, 30] })).toEqual([]);
  });

  it("does not mistake a new round for calls taken back", () => {
    expect(
      findUndoneCalls({
        called: [],
        roundId: 300,
        prevCalled: [5, 12],
        prevRoundId: 200,
      }),
    ).toEqual([]);
  });

  // A row of two numbers, 5 and 12, and a card that follows the calls the
  // way the player board does.
  const grid = gridWith(5);
  grid[0][1] = 12;

  /** @param {{ crossed?: boolean[][], mode?: "player" | "both", unticks?: number[] }} [start] */
  function followingCard({ crossed = emptyCrossed(), mode = "both", unticks = [] } = {}) {
    const manualUnticks = new Set(unticks);
    let prevCalled = /** @type {number[]} */ ([]);
    let lastHandledIndex = 0;
    let trackers = createRowTrackers();
    const card = {
      mode,
      manualUnticks,
      marks: () => crossed[0].slice(0, 2),
      /** @param {number[]} called */
      follow(called) {
        const result = followCalls({
          grid,
          crossed,
          called,
          roundId: 200,
          prevCalled,
          prevRoundId: 200,
          lastHandledIndex,
          manualUnticks,
          mode: card.mode,
        });
        prevCalled = called;
        ({ crossed, lastHandledIndex } = result);
        for (const num of result.undone) manualUnticks.delete(num);
        const events = detectRowEvents(grid, crossed, trackers);
        trackers = events.trackers;
        return { ...events, unmarked: result.unmarked };
      },
    };
    return card;
  }

  it("reopens the row silently and raises Kinh again on the next draw", () => {
    const card = followingCard();
    expect(card.follow([5, 12]).voice).toEqual({ clip: "kinh" });

    const undone = card.follow([5]);
    expect(card.marks()).toEqual([true, false]);
    expect(undone.unmarked).toBe(true);
    expect(undone.uncompleted).toEqual([0]);
    expect(undone.waiting).toEqual([]);
    expect(undone.voice).toBeNull();

    const again = card.follow([5, 12]);
    expect(again.completed).toEqual([0]);
    expect(again.voice).toEqual({ clip: "kinh" });
  });

  it("does not mark calls that were skipped before entering both mode", () => {
    const card = followingCard({ mode: "player" });
    card.follow([5, 12]);
    card.mode = "both";
    card.follow([5, 12]);
    card.follow([5, 12, 30]);
    const undone = card.follow([5, 12]);
    expect(card.marks()).toEqual([false, false]);
    expect(undone.completed).toEqual([]);
    expect(undone.voice).toBeNull();
  });

  it("changes no mark when the number is not on the card", () => {
    const card = followingCard();
    card.follow([5, 30]);
    expect(card.follow([5]).unmarked).toBe(false);
    expect(card.marks()).toEqual([true, false]);
    card.follow([5, 12]);
    expect(card.marks()).toEqual([true, true]);
  });

  it("keeps marks made by hand when the only call is taken back", () => {
    const crossed = emptyCrossed();
    crossed[0][1] = true;
    const card = followingCard({ crossed });
    card.follow([5]);
    card.follow([]);
    expect(card.marks()).toEqual([false, true]);
    card.follow([5]);
    expect(card.marks()).toEqual([true, true]);
  });

  it("forgets the untick, so the number is marked when drawn again", () => {
    const card = followingCard({ unticks: [12] });
    card.follow([5, 12]);
    expect(card.marks()).toEqual([true, false]);
    card.follow([5]);
    expect(card.manualUnticks).toEqual(new Set());
    card.follow([5, 12]);
    expect(card.marks()).toEqual([true, true]);
  });

  it("keeps the marks in player mode", () => {
    const crossed = emptyCrossed();
    crossed[0][0] = true;
    const card = followingCard({ crossed, mode: "player" });
    card.follow([5]);
    expect(card.follow([]).unmarked).toBe(false);
    expect(card.marks()).toEqual([true, false]);
  });
});
