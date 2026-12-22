/**
 * Decides what the rows of a card have to announce after its marks change:
 * which rows were just completed ("Kinh"), which were undone, and which are
 * newly one number away ("Chờ"). Pure, so the caller owns every side effect
 * (dialog, toast, voice, stopping auto-call).
 *
 * @module lib/row-events
 */

import { getWaitingNumber, isRowComplete } from "#lib/game-logic.js";

/**
 * What has already been announced, by row index.
 * @typedef {Object} RowTrackers
 * @property {ReadonlySet<number>} celebrated - complete rows whose Kinh was raised
 * @property {ReadonlySet<number>} notified - waiting rows whose Chờ was raised
 */

/**
 * @typedef {Object} RowEvents
 * @property {number[]} completed - rows completed since the last pass
 * @property {number[]} uncompleted - celebrated rows that lost a mark
 * @property {{ row: number, num: number }[]} waiting - rows newly one away
 * @property {1 | 2} tier - 2 adds confetti: a further Kinh, or a Kinh while
 *   another row is one number away
 * @property {{ clip: "kinh" } | { clip: "cho", num: number } | null} voice -
 *   the single clip to play for this pass
 * @property {RowTrackers} trackers - pass these to the next call
 */

/** @returns {RowTrackers} */
export function createRowTrackers() {
  return { celebrated: new Set(), notified: new Set() };
}

/**
 * Trackers for a card restored from storage: its current rows count as
 * announced, so a reload stays quiet.
 * @param {number[][]} grid
 * @param {boolean[][]} crossed
 * @returns {RowTrackers}
 */
export function seedRowTrackers(grid, crossed) {
  return detectRowEvents(grid, crossed, createRowTrackers()).trackers;
}

/**
 * @param {number[][]} grid
 * @param {boolean[][]} crossed
 * @param {RowTrackers} trackers
 * @returns {RowEvents}
 */
export function detectRowEvents(grid, crossed, trackers) {
  /** @type {Set<number>} */
  const celebrated = new Set();
  /** @type {Set<number>} */
  const notified = new Set();
  /** @type {number[]} */
  const completed = [];
  /** @type {number[]} */
  const uncompleted = [];
  /** @type {{ row: number, num: number }[]} */
  const waiting = [];

  for (let row = 0; row < grid.length; row++) {
    const wasCelebrated = trackers.celebrated.has(row);
    if (isRowComplete(grid, crossed, row)) {
      celebrated.add(row);
      if (!wasCelebrated) completed.push(row);
      continue;
    }
    if (wasCelebrated) uncompleted.push(row);
    const num = getWaitingNumber(grid, crossed, row);
    if (num === null) continue;
    notified.add(row);
    // A celebrated row that is now one away got there by an untick, which is
    // a correction, not news.
    if (!wasCelebrated && !trackers.notified.has(row)) {
      waiting.push({ row, num });
    }
  }

  return {
    completed,
    uncompleted,
    waiting,
    tier: celebrated.size >= 2 || notified.size > 0 ? 2 : 1,
    voice:
      completed.length > 0
        ? { clip: "kinh" }
        : waiting.length > 0
          ? { clip: "cho", num: waiting[0].num }
          : null,
    trackers: { celebrated, notified },
  };
}
