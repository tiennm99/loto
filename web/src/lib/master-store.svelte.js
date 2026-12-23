/**
 * Shared reactive state for the master draw deck. Lifted out of
 * MasterPanel.svelte so the player side can read `called[]` directly
 * (instead of relying on a single-slot bus that loses history).
 *
 * Persisted to localStorage `loto_master`. Mutations replace whole
 * arrays so Svelte's proxy fires reactively for every consumer.
 *
 * @module lib/master-store
 */

const STORAGE_KEY = "loto_master";
/** Hard cap so a poisoned origin can't stall the UI on mount.
 *  90-number called list serializes to ~500 bytes; 16 KB has 30× headroom. */
const MAX_STORAGE_BYTES = 16_384;

export const masterState = $state({
  /** @type {number[]} */
  called: [],
  /** @type {number[]} */
  remaining: [],
  /**
   * Identifies the round, so a player card can tell whether its marks belong
   * to it. 0 = unknown (no round yet, or saved without an id).
   */
  roundId: 0,
  /**
   * True once `loadMaster()` has run at least once in this tab's current
   * active session. Consumers should gate `saveMaster()` on this so a
   * component that mounts (or remounts after reclaiming a frozen tab)
   * never persists stale in-memory state over a peer tab's newer writes
   * before this tab has re-read localStorage.
   */
  hydrated: false,
});

function shuffled1to90() {
  const all = Array.from({ length: 90 }, (_, i) => i + 1);
  for (let i = all.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [all[i], all[j]] = [all[j], all[i]];
  }
  return all;
}

/** @param {unknown} v */
function isValidNumberArray(v) {
  return (
    Array.isArray(v) &&
    v.every((n) => Number.isInteger(n) && n >= 1 && n <= 90)
  );
}

/** A bad id must not cost the user a valid round, so it only becomes 0.
 *  @param {unknown} v */
function validRoundId(v) {
  return typeof v === "number" && Number.isSafeInteger(v) && v > 0 ? v : 0;
}

/**
 * Same rule as the Android loader: a restored round must split the
 * 90-number deck exactly — no duplicates, no overlap, nothing missing.
 * An overlapping or short deck (partial write, tampered storage) would
 * make player auto-cross mark a cell twice or never. Both arrays empty
 * is also accepted: it is what a tab persists before any round starts.
 * @param {number[]} called
 * @param {number[]} remaining
 */
function isCompleteDeckPartition(called, remaining) {
  const total = called.length + remaining.length;
  if (total === 0) return true;
  if (total !== 90) return false;
  return new Set([...called, ...remaining]).size === total;
}

export function loadMaster() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw || raw.length > MAX_STORAGE_BYTES) return;
    const parsed = JSON.parse(raw, (k, v) =>
      k === "__proto__" || k === "constructor" ? undefined : v,
    );
    if (
      !parsed ||
      !isValidNumberArray(parsed.called) ||
      !isValidNumberArray(parsed.remaining) ||
      !isCompleteDeckPartition(parsed.called, parsed.remaining)
    ) {
      return;
    }
    masterState.called = parsed.called;
    masterState.remaining = parsed.remaining;
    masterState.roundId = validRoundId(parsed.roundId);
  } catch {
    /* private mode / corrupt JSON — leave defaults */
  } finally {
    masterState.hydrated = true;
  }
}

export function saveMaster() {
  try {
    localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({
        called: masterState.called,
        remaining: masterState.remaining,
        roundId: masterState.roundId,
      }),
    );
  } catch {
    /* see loadMaster */
  }
}

/** Start a fresh round: empty called, full shuffled remaining. */
export function startNewGame() {
  masterState.called = [];
  masterState.remaining = shuffled1to90();
  masterState.roundId = Date.now();
}

/**
 * Draw the next number from `remaining` into `called`.
 * @returns {number | null} the drawn number, or null if exhausted
 */
export function drawNext() {
  if (masterState.remaining.length === 0) return null;
  const next = masterState.remaining[0];
  masterState.called = [...masterState.called, next];
  masterState.remaining = masterState.remaining.slice(1);
  return next;
}

/**
 * Take back the last draw. The number returns to a random place in the deck,
 * so nobody can tell when it will come out again. The round stays the same
 * one: its id does not change, also when nothing is left in `called`.
 * @returns {number | null} the number taken back, or null if none was drawn
 */
export function undoLastCall() {
  const { called, remaining } = masterState;
  if (called.length === 0) return null;
  const number = called[called.length - 1];
  const at = Math.floor(Math.random() * (remaining.length + 1));
  masterState.called = called.slice(0, -1);
  masterState.remaining = [
    ...remaining.slice(0, at),
    number,
    ...remaining.slice(at),
  ];
  return number;
}
