/**
 * Signals between panels that never import each other. Auto-call lives in
 * MasterPanel, but the reasons to hold it back live elsewhere: Settings
 * covering the screen, or a row completing on the player card.
 *
 * @module lib/caller-signals
 */

export const callerSignals = $state({
  /** True while an overlay hides the caller; auto-call waits, then resumes. */
  paused: false,
  /** Bumped by {@link stopAutoCall}; auto-call turns itself off on a change. */
  stopRequests: 0,
});

/** @param {boolean} paused */
export function setCallerPaused(paused) {
  callerSignals.paused = paused;
}

/** Stop auto-call for good; the caller has to press "Bắt đầu" again. */
export function stopAutoCall() {
  callerSignals.stopRequests += 1;
}
