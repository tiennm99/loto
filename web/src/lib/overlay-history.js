/**
 * Makes the back gesture close the topmost overlay instead of leaving the app.
 *
 * Each open overlay pushes one sentinel history entry. A back press pops it,
 * `popstate` fires, and we close the newest overlay. Only when nothing is left
 * to pop does back reach the native layer, which then asks before exiting
 * (see `MainActivity.handleOnBackPressed`).
 *
 * Browsers get the same behaviour for free — browser back closes the modal
 * rather than leaving the page.
 *
 * SvelteKit interop: its client router gates its own `popstate` handler on
 * `event.state?.[HISTORY_INDEX]`. Our sentinel state deliberately omits that
 * key, so the router ignores these entries and no navigation is triggered.
 * Don't spread `history.state` into the sentinel — that would reintroduce the
 * key and hand our events to the router.
 *
 * @module lib/overlay-history
 */

/** @typedef {{ id: number, close: () => void }} OverlayEntry */

/** Open overlays, oldest first. Closing is LIFO. */
/** @type {OverlayEntry[]} */
const stack = [];

let seq = 0;

/** Sentinel entries in the history, once any traversal in flight has landed. */
let sentinels = 0;

/**
 * True while a `history.go()` of ours has not produced its `popstate` yet.
 * That event must not close an overlay, and nothing may be pushed before it:
 * the traversal is asynchronous and would remove the new entry instead.
 */
let traversing = false;

/** @type {ReturnType<typeof setTimeout> | null} */
let cleanup = null;

let listening = false;

/**
 * Bring the number of sentinels in line with the open overlays. Comparing
 * totals, rather than undoing one push per close, is what lets one dialog
 * replace another: the new one simply takes over the old one's entry.
 */
function reconcile() {
  if (traversing) return; // runs again when the popstate arrives
  while (sentinels < stack.length) {
    history.pushState({ lotoOverlay: stack[sentinels].id }, "");
    sentinels++;
  }
  const surplus = sentinels - stack.length;
  if (surplus > 0) {
    sentinels -= surplus;
    traversing = true;
    history.go(-surplus);
  }
}

function onPopState() {
  if (traversing) {
    traversing = false;
    reconcile();
    return;
  }
  if (sentinels > 0) sentinels--;
  const entry = stack.pop();
  entry?.close();
}

/** Installed on first use and left in place for the page lifetime. */
function startListening() {
  if (listening) return;
  window.addEventListener("popstate", onPopState);
  listening = true;
}

/** @param {OverlayEntry} entry */
function dispose(entry) {
  const i = stack.indexOf(entry);
  // Already gone — closed by a back press, which ran `close()` itself.
  if (i === -1) return;
  stack.splice(i, 1);
  // Not at once: another overlay may be about to open in the same update.
  cleanup ??= setTimeout(() => {
    cleanup = null;
    reconcile();
  }, 0);
}

/**
 * Register an open overlay. Call on open; call the returned function when the
 * overlay closes by any other route (button, Escape, backdrop tap) so the
 * sentinel is popped and history stays balanced.
 *
 * Nested overlays close LIFO, and disposing a non-top overlay keeps the
 * remaining ones closable by back.
 *
 * @param {() => void} close — closes this overlay; must be idempotent-safe
 * @returns {() => void} dispose
 */
export function pushOverlay(close) {
  if (typeof window === "undefined") return () => {};
  const entry = { id: ++seq, close };
  stack.push(entry);
  startListening();
  if (sentinels < stack.length) reconcile();
  return () => dispose(entry);
}

/** Test-only teardown so module state doesn't leak across cases. */
export function _resetOverlayHistoryForTest() {
  stack.length = 0;
  sentinels = 0;
  traversing = false;
  if (cleanup) clearTimeout(cleanup);
  cleanup = null;
}
