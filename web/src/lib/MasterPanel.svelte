<script>
  /**
   * The caller's panel: draws numbers by hand or on a timer and tracks them.
   * @module lib/MasterPanel
   */
  import { tick } from "svelte";

  import CallerBar from "#lib/CallerBar.svelte";
  import CallerBoard from "#lib/CallerBoard.svelte";
  import CallerHero from "#lib/CallerHero.svelte";
  import CallerHistory from "#lib/CallerHistory.svelte";
  import { callerSignals } from "#lib/caller-signals.svelte.js";
  import ConfirmDialog from "#lib/ConfirmDialog.svelte";
  import { forgetStoredCall, saveManualUnticks } from "#lib/game-logic.js";
  import {
    drawNext,
    masterState,
    saveMaster,
    startNewGame,
    undoLastCall,
  } from "#lib/master-store.svelte.js";
  import MasterEmptyState from "#lib/MasterEmptyState.svelte";
  import { settings } from "#lib/settings-store.svelte.js";
  import { cancelPlayback, playNumber, unlockAudio } from "#lib/voice.js";
  import { setWakeLock } from "#lib/wake-lock.js";

  /** A second tap this soon after a manual draw is an accidental double tap. */
  const DOUBLE_TAP_MS = 600;
  /** Enough 36px tokens to fill the widest caller column; the rest is clipped. */
  const RECENT_COUNT = 16;

  let heroEl = $state(/** @type {HTMLElement | null} */ (null));
  let doneEl = $state(/** @type {HTMLElement | null} */ (null));
  let headingEl = $state(/** @type {HTMLElement | null} */ (null));
  let confirmingNewGame = $state(false);
  /** Number whose undo is being confirmed; null = not asking. */
  let undoing = $state(/** @type {number | null} */ (null));
  let autoRunning = $state(false);
  // Bumped on each draw and on every (re-)arm of the auto-call interval —
  // signals AutoCountdown to reset its ring.
  let tickCount = $state(0);

  // Round is "active" once a game has been started (remaining filled or
  // called populated). `called.length === 0 && remaining.length === 0`
  // means no game in progress → show empty state.
  const hasGame = $derived(
    masterState.called.length > 0 || masterState.remaining.length > 0,
  );
  const isLive = $derived(masterState.remaining.length > 0);
  const lastCalled = $derived(masterState.called.at(-1) ?? null);
  // Newest first, without the number already shown in the hero.
  const recent = $derived(
    masterState.called.slice(-RECENT_COUNT - 1, -1).reverse(),
  );
  // Two columns of its own. In "both" mode the page already puts this panel
  // in a column, so it keeps the stacked layout there.
  const split = $derived(settings.mode === "master" && hasGame);
  // The host cannot see the numbers behind an overlay, so none are drawn.
  const autoHeld = $derived(
    callerSignals.paused || confirmingNewGame || undoing !== null,
  );

  // Master state hydration lives in `+layout.svelte` so it runs before
  // any panel mounts — otherwise PlayerBoard would baseline its cursor
  // against an empty `masterState.called` and replay the back-history
  // when MasterPanel later loads.
  $effect(() => {
    // Subscribe to every saved field so any mutation re-saves. Gated on
    // `hydrated` so a mount can never persist stale in-memory state before
    // `loadMaster()` has (re-)run — see `claimActiveTab()` in
    // active-tab.svelte.js for the reclaim-a-frozen-tab case this guards.
    masterState.called;
    masterState.remaining;
    masterState.roundId;
    if (masterState.hydrated) saveMaster();
  });

  // Auto-call interval. Single $effect that depends on autoRunning,
  // autoHeld, settings.autoCallSpeed, AND settings.autoCallEnabled — Svelte
  // tears down + re-arms cleanly whenever any of them change, so a hold ends
  // with a full fresh interval. Includes the
  // "user disabled auto setting mid-run" auto-stop as part of the same
  // dependency tracking.
  $effect(() => {
    if (!autoRunning) return;
    if (!settings.autoCallEnabled) {
      autoRunning = false;
      return;
    }
    if (autoHeld) return;
    // No tickCount bump here on purpose: `tickCount++` would read tickCount
    // and turn this effect into its own dependency (effect_update_depth_exceeded).
    // AutoCountdown's reset effect already re-baselines on `running` rising
    // edge and on `duration` change, so re-arms are covered without our help.
    const ms = settings.autoCallSpeed * 1000;
    const id = setInterval(draw, ms);
    return () => clearInterval(id);
  });

  // Requests made before this panel existed are not for this run.
  let seenStopRequests = callerSignals.stopRequests;
  $effect(() => {
    if (callerSignals.stopRequests === seenStopRequests) return;
    seenStopRequests = callerSignals.stopRequests;
    autoRunning = false;
  });

  // Stop any in-flight clip when the component unmounts (e.g. master mode
  // toggled off mid-clip) so audio doesn't outlive the panel.
  $effect(() => () => cancelPlayback());

  // Hold the screen awake while numbers are still to be called. Auto-call
  // advances on a timer with no touch input, so without this the display
  // sleeps mid-round and the WebView throttles the interval.
  //
  // Keyed on `isLive` rather than `hasGame`: `hasGame` never returns to
  // false once a round starts, which would pin the screen on for a finished
  // board. It must stay a derived boolean: reading `remaining` here would
  // drop and re-request the lock on every draw. Player-only mode never mounts this panel — those screens stay
  // awake from the user's own cell taps. Android drops the lock whenever the
  // page hides, so a backgrounded app holds nothing.
  $effect(() => {
    setWakeLock(isLive);
    return () => setWakeLock(false);
  });

  // Caller-only mode: bring the hero back into view on each new draw, unless
  // it is already there. In "both" mode the page never scrolls on a draw,
  // because the host may be marking their own card and the caller bar shows
  // the number. Flagged by the draw itself so reloading with a saved round
  // does not move the page on mount.
  let drewJustNow = false;

  $effect(() => {
    if (lastCalled === null || !drewJustNow) return;
    drewJustNow = false;
    // The draw button is gone after the last number; hand focus to the
    // message instead of dropping it, unless a dialog has just taken it.
    if (!isLive && !document.querySelector('[aria-modal="true"]')) {
      doneEl?.focus({ preventScroll: true });
    }
    if (settings.mode === "master") scrollHeroIntoView();
  });

  function scrollHeroIntoView() {
    requestAnimationFrame(() => {
      if (!heroEl) return;
      const { top, bottom } = heroEl.getBoundingClientRect();
      if (top >= 0 && bottom <= window.innerHeight) return;
      const reduceMotion = window.matchMedia?.(
        "(prefers-reduced-motion: reduce)",
      ).matches;
      heroEl.scrollIntoView({
        behavior: reduceMotion ? "auto" : "smooth",
        block: "center",
      });
    });
  }

  function handleNewGame() {
    if (masterState.called.length > 0) confirmingNewGame = true;
    else beginNewGame();
  }

  function beginNewGame() {
    confirmingNewGame = false;
    cancelPlayback();
    autoRunning = false;
    startNewGame();
    // Unticks refer to calls of the round that just ended. In "both" mode the
    // mounted card drops its own; here only the saved card can hold any.
    if (settings.mode === "master") saveManualUnticks(new Set());
  }

  async function undoCall() {
    undoing = null;
    cancelPlayback();
    // Off for good, not just held: the host is correcting something and
    // decides when to go on.
    autoRunning = false;
    const number = undoLastCall();
    if (number !== null && settings.mode === "master") {
      forgetStoredCall(number, masterState.roundId);
    }
    // The undo button leaves with the last call; keep the focus in the panel.
    await tick();
    if (lastCalled === null) headingEl?.focus({ preventScroll: true });
  }

  function draw() {
    const next = drawNext();
    if (next === null) return;
    if (masterState.remaining.length === 0) autoRunning = false;
    drewJustNow = true;
    tickCount++;
    if (settings.voiceEnabledMaster) playNumber(next);
  }

  let lastManualDrawAt = -Infinity;

  function handleManualDraw() {
    const now = performance.now();
    if (now - lastManualDrawAt < DOUBLE_TAP_MS) return;
    lastManualDrawAt = now;
    // Playback started by the auto-call timer is not a user gesture for iOS,
    // so the shared <audio> element is primed on real clicks.
    unlockAudio();
    draw();
  }

  function toggleAuto() {
    unlockAudio();
    autoRunning = !autoRunning;
  }
</script>

<section
  aria-labelledby="caller-heading"
  class={[!hasGame && "mx-auto max-w-2xl", { split }]}
>
  <!-- Without the split this wrapper has no box, so the sticky bar is bounded
       by the whole panel rather than by the controls. -->
  <div class="controls">
    <div class="mb-3 flex items-center justify-between gap-3">
      <h2
        id="caller-heading"
        bind:this={headingEl}
        tabindex="-1"
        class="rounded-md text-xl font-bold tracking-wider uppercase text-amber-700 dark:text-amber-400"
      >
        Quản trò
      </h2>
      <button
        type="button"
        onclick={handleNewGame}
        class="btn {isLive ? 'btn-outline-amber' : 'btn-amber'}"
      >
        Ván mới
      </button>
    </div>

    {#if isLive}
      <CallerBar
        number={lastCalled}
        calledCount={masterState.called.length}
        autoEnabled={settings.autoCallEnabled}
        {autoRunning}
        {autoHeld}
        autoSpeed={settings.autoCallSpeed}
        tickKey={tickCount}
        ondraw={handleManualDraw}
        ontoggle={toggleAuto}
      />
    {/if}

    {#if hasGame}
      <div class="mb-4 wide:mt-2">
        <CallerHero
          number={lastCalled}
          calledCount={masterState.called.length}
          remainingCount={masterState.remaining.length}
          autoSpeed={settings.autoCallEnabled ? settings.autoCallSpeed : null}
          drawKey={tickCount}
          {split}
          bind:element={heroEl}
          bind:doneElement={doneEl}
        />
      </div>

      <div class="mb-4">
        <!-- As tall as the button, so nothing moves when it comes and goes. -->
        <div class="mb-1.5 flex min-h-11 items-center justify-between gap-3">
          <p class="text-sm text-slate-600 dark:text-slate-300">
            Các số trước đó
          </p>
          {#if lastCalled !== null}
            <button
              type="button"
              onclick={() => (undoing = lastCalled)}
              class="btn btn-outline min-h-11 px-4 text-sm"
            >
              Bỏ số vừa xổ
            </button>
          {/if}
        </div>
        <div class="flex h-9 gap-1.5 overflow-hidden">
          {#each recent as num (num)}
            <span class="token tan-tan-num h-9 w-9 border-2 text-xl">{num}</span>
          {/each}
        </div>
      </div>
    {/if}
  </div>

  {#if hasGame}
    <div class="board min-w-0">
      <CallerBoard
        called={masterState.called}
        textScale={settings.boardTextScale}
      />
      {#if masterState.called.length > 0}
        <CallerHistory called={masterState.called} />
      {/if}
    </div>
  {:else}
    <MasterEmptyState />
  {/if}
</section>

{#if confirmingNewGame}
  <ConfirmDialog
    title="Bắt đầu ván mới?"
    body="Đã xổ {masterState.called.length} số. Các số này sẽ bị xoá."
    confirmLabel="Ván mới"
    cancelLabel={isLive ? "Chơi tiếp" : "Thôi"}
    tone="amber"
    onconfirm={beginNewGame}
    oncancel={() => (confirmingNewGame = false)}
  />
{:else if undoing !== null}
  <ConfirmDialog
    title="Bỏ số {undoing}?"
    body="Số này sẽ quay lại bộ số và có thể xổ lại sau."
    confirmLabel="Bỏ số"
    cancelLabel="Thôi"
    tone="amber"
    onconfirm={undoCall}
    oncancel={() => (undoing = null)}
  />
{/if}

<style>
  .controls {
    display: contents;
  }
  /* Same condition as the `wide:` variant in app.css. */
  @media (min-width: 64rem),
    (min-width: 40rem) and (max-height: 31.25rem) and (orientation: landscape) {
    .split {
      display: grid;
      grid-template-columns: minmax(300px, 5fr) 7fr;
      gap: 24px;
      align-items: start;
    }
    .split .controls {
      display: block;
      position: sticky;
      top: env(safe-area-inset-top);
      min-width: 0;
    }
  }
  @media (min-width: 64rem) and (min-height: 31.26rem) {
    .split {
      gap: 48px;
    }
    /* Whole board on screen: 180px is the page header plus a small margin,
       9/11 the board's proportions. */
    .split .board {
      width: max(480px, min(100%, (100dvh - 180px) * 9 / 11));
      justify-self: center;
    }
  }
</style>
