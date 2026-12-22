import { describe, expect, it } from "vitest";
import {
  createRowTrackers,
  detectRowEvents,
  seedRowTrackers,
} from "./row-events.js";

const GRID = [
  [3, 0, 21, 0, 45, 0, 67, 0, 82],
  [0, 12, 0, 34, 0, 56, 0, 70, 88],
  [8, 17, 0, 0, 48, 0, 69, 78, 0],
];

/** @param {number[]} marked */
function marks(...marked) {
  return GRID.map((row) => row.map((n) => n > 0 && marked.includes(n)));
}

const ROW_0 = [3, 21, 45, 67, 82];
const ROW_1 = [12, 34, 56, 70, 88];

/**
 * Feed successive mark states through the detector, as the card does.
 * @param {boolean[][][]} states
 */
function play(...states) {
  let trackers = createRowTrackers();
  return states.map((crossed) => {
    const events = detectRowEvents(GRID, crossed, trackers);
    trackers = events.trackers;
    return events;
  });
}

describe("detectRowEvents", () => {
  it("reports nothing on an unmarked card", () => {
    const [e] = play(marks());
    expect(e).toMatchObject({
      completed: [],
      uncompleted: [],
      waiting: [],
      voice: null,
    });
  });

  it("reports Chờ once while the row stays one away", () => {
    const [first, second] = play(
      marks(3, 21, 45, 67),
      marks(3, 21, 45, 67, 12),
    );
    expect(first.waiting).toEqual([{ row: 0, num: 82 }]);
    expect(first.voice).toEqual({ clip: "cho", num: 82 });
    expect(second.waiting).toEqual([]);
    expect(second.voice).toBeNull();
  });

  it("reports Kinh once while the row stays complete", () => {
    const [first, second] = play(marks(...ROW_0), marks(...ROW_0, 12));
    expect(first.completed).toEqual([0]);
    expect(first.voice).toEqual({ clip: "kinh" });
    expect(second.completed).toEqual([]);
    expect(second.voice).toBeNull();
  });

  it("complete, untick, re-complete gives two Kinh events", () => {
    const events = play(
      marks(...ROW_0),
      marks(3, 21, 45, 67),
      marks(...ROW_0),
    );
    expect(events.map((e) => e.completed)).toEqual([[0], [], [0]]);
    expect(events.map((e) => e.uncompleted)).toEqual([[], [0], []]);
  });

  it("unticking a complete row raises no new Chờ, then or later", () => {
    const [, untick, unrelated] = play(
      marks(...ROW_0),
      marks(3, 21, 45, 67),
      marks(3, 21, 45, 67, 12),
    );
    expect(untick.waiting).toEqual([]);
    expect(untick.voice).toBeNull();
    expect(unrelated.waiting).toEqual([]);
  });

  it("raises Chờ again when a row falls back and becomes one away anew", () => {
    const events = play(
      marks(3, 21, 45, 67),
      marks(3, 21, 45),
      marks(3, 21, 45, 82),
    );
    expect(events.map((e) => e.waiting)).toEqual([
      [{ row: 0, num: 82 }],
      [],
      [{ row: 0, num: 67 }],
    ]);
  });

  it("Kinh and Chờ in one pass reports both but only Kinh for voice", () => {
    const [e] = play(marks(...ROW_0, 12, 34, 56, 70));
    expect(e.completed).toEqual([0]);
    expect(e.waiting).toEqual([{ row: 1, num: 88 }]);
    expect(e.voice).toEqual({ clip: "kinh" });
  });

  it("reports every row that becomes one away in the same pass", () => {
    const [e] = play(marks(3, 21, 45, 67, 12, 34, 56, 70, 8, 17, 48, 69));
    expect(e.waiting).toEqual([
      { row: 0, num: 82 },
      { row: 1, num: 88 },
      { row: 2, num: 78 },
    ]);
    expect(e.voice).toEqual({ clip: "cho", num: 82 });
  });

  it("does not modify the trackers it is given", () => {
    const trackers = createRowTrackers();
    detectRowEvents(GRID, marks(...ROW_0, 12, 34, 56, 70), trackers);
    expect(trackers).toEqual(createRowTrackers());
  });
});

describe("celebration tier", () => {
  it("is 1 for a first Kinh with no other row close", () => {
    expect(play(marks(...ROW_0, 12))[0].tier).toBe(1);
  });

  it("is 2 for a first Kinh while another row waits", () => {
    expect(play(marks(...ROW_0, 12, 34, 56, 70))[0].tier).toBe(2);
  });

  it("is 2 for a second Kinh on the same card", () => {
    const [, second] = play(marks(...ROW_0), marks(...ROW_0, ...ROW_1));
    expect(second.completed).toEqual([1]);
    expect(second.tier).toBe(2);
  });

  it("drops back to 1 when the earlier Kinh was undone", () => {
    const [, , third] = play(
      marks(...ROW_0),
      marks(3, 21),
      marks(3, 21, ...ROW_1),
    );
    expect(third.completed).toEqual([1]);
    expect(third.tier).toBe(1);
  });
});

describe("seedRowTrackers", () => {
  it("keeps a restored card quiet but still raises later events", () => {
    const restored = marks(...ROW_0, 12, 34, 56, 70);
    const trackers = seedRowTrackers(GRID, restored);
    const quiet = detectRowEvents(GRID, restored, trackers);
    expect(quiet.completed).toEqual([]);
    expect(quiet.waiting).toEqual([]);

    const next = detectRowEvents(
      GRID,
      marks(...ROW_0, ...ROW_1),
      quiet.trackers,
    );
    expect(next.completed).toEqual([1]);
  });
});
