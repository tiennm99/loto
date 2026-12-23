<script>
  import { untrack } from "svelte";
  import { SvelteSet } from "svelte/reactivity";

  import { stopAutoCall } from "#lib/caller-signals.svelte.js";
  import ConfirmDialog from "#lib/ConfirmDialog.svelte";
  import {
    generateGrid,
    getWaitingNumber,
    isRowComplete,
    loadCardRound,
    loadCrossedState,
    loadGrid,
    loadManualUnticks,
    saveCardRound,
    saveCrossedState,
    saveGrid,
    saveManualUnticks,
  } from "#lib/game-logic.js";
  import KinhDialog from "#lib/KinhDialog.svelte";
  import { masterState } from "#lib/master-store.svelte.js";
  import {
    applyMasterCalls,
    checkCardRound,
    followCalls,
    freshCardRound,
  } from "#lib/player-auto-cross.js";
  import PlayerEmptyState from "#lib/PlayerEmptyState.svelte";
  import {
    createRowTrackers,
    detectRowEvents,
    seedRowTrackers,
  } from "#lib/row-events.js";
  import { saveSettings, settings } from "#lib/settings-store.svelte.js";
  import {
    cancelPlayback,
    playBingo,
    playWaiting,
    unlockAudio,
  } from "#lib/voice.js";

  const STORAGE_PREFIX = "loto";
  const TOAST_MS = 5000;

  function prefersReducedMotion() {
    return (
      typeof window !== "undefined" &&
      window.matchMedia?.("(prefers-reduced-motion: reduce)").matches
    );
  }

  let grid = $state(/** @type {number[][] | null} */ (null));
  let crossed = $state(/** @type {boolean[][]} */ ([]));
  // Numbers the user explicitly unticked AFTER an auto-cross; suppresses
  // re-cross on subsequent passes (e.g. regen replay). Manual re-ticks
  // remove from the set.
  /** @type {SvelteSet<number>} */
  const manualUnticks = new SvelteSet();

  /** Row (0-based) shown in the Kinh dialog; null = closed. */
  let kinhRow = $state(/** @type {number | null} */ (null));
  let kinhConfetti = $state(false);
  /** Which confirmation is open, if any. */
  let asking = $state(/** @type {"new-card" | "clear" | null} */ (null));

  /**
   * "Chờ" toast. The id is new for every toast so `{#key}` remounts the node:
   * a reused node would not restart its CSS fade.
   */
  let toast = $state(/** @type {{ id: number, text: string } | null} */ (null));
  /** Text of the live region, with an id so repeating a text is announced. */
  let announcement = $state({ id: 0, text: "" });

  // Bookkeeping nothing renders, so it stays outside Svelte's reactivity:
  // every write happens next to a reactive one that already triggers the
  // effects reading it.
  /** @type {ReturnType<typeof setTimeout> | null} */
  let toastTimer = null;
  let rowTrackers = createRowTrackers();
  /** Round the marks belong to (see `checkCardRound`). 0 = none. */
  let cardRound = 0;
  // The caller's round and calls as of the last pass, to tell a call that was
  // taken back from a new round.
  let prevRoundId = 0;
  /** @type {number[]} */
  let prevCalled = [];
  // How many entries of masterState.called are already replayed. Advances
  // even on no-op passes so a single draw never re-fires.
  let lastHandledIndex = 0;

  const hasMarks = $derived(crossed.some((row) => row.some(Boolean)));

  /** @param {Iterable<number>} values */
  function replaceManualUnticks(values) {
    manualUnticks.clear();
    for (const value of values) manualUnticks.add(value);
  }

  // Memoized per-row completeness — avoid 81×/render isRowComplete calls.
  // Reads `grid` into a local `g` first: TS can't carry the null-narrowing
  // from the ternary condition into the `.map()` callback closure for a
  // mutable outer binding, even though nothing reassigns `grid` mid-eval.
  const rowCompleteness = $derived.by(() => {
    const g = grid;
    return g && crossed.length
      ? g.map((_, r) => isRowComplete(g, crossed, r))
      : [];
  });

  // Per-row "Chờ" flag — one cell away AND not already complete. Reuses
  // rowCompleteness so we don't re-walk the row twice.
  const waitingRows = $derived.by(() => {
    const g = grid;
    return g && crossed.length
      ? g.map(
          (_, r) =>
            !rowCompleteness[r] &&
            getWaitingNumber(g, crossed, r) !== null,
        )
      : [];
  });

  // "row,col" keys of cells holding the awaited number for any waiting
  // row. Drives the per-cell pulse animation so the user can spot which
  // number to find without reading text. Multiple rows may be waiting
  // simultaneously — each gets its own pulsing cell.
  const waitingCells = $derived.by(() => {
    /** @type {Set<string>} */
    const set = new SvelteSet();
    if (!grid || crossed.length === 0) return set;
    for (let r = 0; r < grid.length; r++) {
      if (rowCompleteness[r]) continue;
      const num = getWaitingNumber(grid, crossed, r);
      if (num === null) continue;
      const c = grid[r].indexOf(num);
      if (c >= 0) set.add(`${r},${c}`);
    }
    return set;
  });

  /** The five numbers of the row in the Kinh dialog, left to right. */
  const kinhNumbers = $derived(
    grid && kinhRow !== null ? grid[kinhRow].filter((n) => n > 0) : [],
  );
  // Only in "both" mode is this device also the caller, able to check a win.
  const kinhNotCalled = $derived(
    settings.mode === "both"
      ? kinhNumbers.filter((n) => !masterState.called.includes(n))
      : null,
  );

  /** @param {string} text */
  function announce(text) {
    announcement = { id: announcement.id + 1, text };
  }

  function dismissToast() {
    toast = null;
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = null;
  }

  /** @param {string} text - the awaited number, or several */
  function showToast(text) {
    dismissToast();
    toast = { id: announcement.id, text };
    toastTimer = setTimeout(() => {
      dismissToast();
      if (kinhRow === null) announce("");
    }, TOAST_MS);
  }

  // An outdated text must not stay behind for screen readers to browse into,
  // hence the empty announcements here and when the toast expires.
  function closeKinh() {
    kinhRow = null;
    announce("");
  }

  // Initial load from localStorage. Re-runs if STORAGE_PREFIX changes.
  $effect(() => {
    const savedGrid = loadGrid(STORAGE_PREFIX);
    if (!savedGrid) return;

    grid = savedGrid;
    const savedCrossed =
      loadCrossedState(STORAGE_PREFIX) ??
      savedGrid.map((row) => row.map(() => false));
    crossed = savedCrossed;
    replaceManualUnticks(loadManualUnticks(STORAGE_PREFIX));
    cardRound = loadCardRound(STORAGE_PREFIX);
    rowTrackers = seedRowTrackers(savedGrid, savedCrossed);
    // No cursor baseline here on purpose. We let `lastHandledIndex` stay
    // at its initial 0 so the auto-cross effect re-applies the full
    // master history. Already-crossed cells are skipped by
    // `findUncrossedCell`, so reload is idempotent. This avoids racing
    // mount order between PlayerBoard and MasterPanel mode toggles.
  });

  // Persist manualUnticks whenever it changes.
  $effect(() => {
    if (grid) saveManualUnticks(manualUnticks, STORAGE_PREFIX);
  });

  // Persist crossed state on change
  $effect(() => {
    if (crossed.length > 0) saveCrossedState(crossed, STORAGE_PREFIX);
  });

  // Announce rows that were completed or came one number away.
  $effect(() => {
    if (!grid || crossed.length === 0) return;
    const events = detectRowEvents(grid, crossed, rowTrackers);
    rowTrackers = events.trackers;
    // Untracked: the reactions read and write their own state, and must run
    // once per change of the marks, not when a setting changes.
    untrack(() => reactToRows(events));
  });

  /** @param {import("#lib/row-events.js").RowEvents} events */
  function reactToRows({ completed, uncompleted, waiting, tier, voice }) {
    if (kinhRow !== null && uncompleted.includes(kinhRow)) closeKinh();

    if (waiting.length > 0) {
      const text = waiting.map((w) => w.num).join(", ");
      announce(`Chờ ${text}`);
      showToast(text);
    } else if (completed.length > 0) {
      dismissToast();
    }

    if (completed.length > 0) {
      kinhRow = completed[completed.length - 1];
      kinhConfetti = tier === 2;
      announce(`Kinh! Hàng ${completed.map((row) => row + 1).join(", ")}`);
      // The caller stops to check a win; carrying on is their decision.
      if (settings.mode === "both") stopAutoCall();
    }

    // In "both" mode one device speaks for caller and player, so the
    // caller's voice switch covers Chờ/Kinh too.
    const speak =
      settings.voiceEnabledPlayer ||
      (settings.voiceEnabledMaster && settings.mode === "both");
    if (!speak || !voice) return;
    if (voice.clip === "kinh") playBingo();
    else playWaiting(voice.num);
  }

  // Stop any in-flight clip + dismiss any pending toast on unmount so
  // audio and timers don't outlive the board.
  $effect(() => () => {
    cancelPlayback();
    dismissToast();
  });

  // Follow the caller in "both" mode. Reads the full `masterState.called`
  // history, so draws made while the card was not mounted are caught up.
  //
  // The round check comes first: replaying onto marks from an earlier round
  // would complete rows with numbers that were never called.
  //
  // Self-write safety: writes to `crossed` happen only on a reset (after
  // which the round matches) or when a draw flips a cell (after which the
  // cursor is at the end), so a re-run is always a no-op.
  $effect(() => {
    const called = masterState.called;
    const roundId = masterState.roundId ?? 0;
    const check = checkCardRound({
      mode: settings.mode,
      roundId,
      cardRound,
      calledCount: called.length,
      prevCalledCount: prevCalled.length,
      prevRoundId,
    });
    const previous = { prevCalled, prevRoundId };
    prevCalled = called;
    prevRoundId = roundId;
    if (grid && check === "reset") {
      const g = grid;
      rowTrackers = createRowTrackers();
      untrack(() => (crossed = resetMarks(g)));
      return;
    }
    if (grid && check === "adopt") setCardRound(roundId);

    const result = followCalls({
      grid,
      crossed,
      called,
      roundId,
      ...previous,
      lastHandledIndex,
      manualUnticks,
      mode: settings.mode,
    });
    lastHandledIndex = result.lastHandledIndex;
    if (result.crossed !== crossed) crossed = result.crossed;
    untrack(() => {
      for (const num of result.undone) manualUnticks.delete(num);
      if (!result.unmarked) return;
      dismissToast();
      if (kinhRow === null) announce("");
    });
  });

  /** @param {number} roundId */
  function setCardRound(roundId) {
    cardRound = roundId;
    saveCardRound(roundId, STORAGE_PREFIX);
  }

  /**
   * Forget everything marked, and return the marks to start from: blank, or
   * in "both" mode the numbers called so far in this round. What was already
   * announced is the caller's to forget (`rowTrackers`).
   * @param {number[][]} g
   */
  function resetMarks(g) {
    manualUnticks.clear();
    dismissToast();
    closeKinh();
    const result = applyMasterCalls({
      grid: g,
      crossed: g.map((row) => row.map(() => false)),
      called: masterState.called,
      lastHandledIndex: 0,
      manualUnticks,
      mode: settings.mode,
    });
    lastHandledIndex = result.lastHandledIndex;
    setCardRound(freshCardRound(settings.mode, masterState.roundId ?? 0));
    return result.crossed;
  }

  function createCard() {
    cancelPlayback();
    const newGrid = generateGrid();
    rowTrackers = createRowTrackers();
    const newCrossed = resetMarks(newGrid);
    grid = newGrid;
    crossed = newCrossed;
    saveGrid(newGrid, STORAGE_PREFIX);
    saveCrossedState(newCrossed, STORAGE_PREFIX);
    saveManualUnticks(manualUnticks, STORAGE_PREFIX);
  }

  function clearMarks() {
    if (!grid) return;
    cancelPlayback();
    // The row trackers stay: a row that was already announced and that the
    // replay completes again is not a new Kinh.
    crossed = resetMarks(grid);
  }

  // Both ask only when there are marks to lose.
  function handleGenerate() {
    if (hasMarks) asking = "new-card";
    else createCard();
  }

  function handleClear() {
    if (hasMarks) asking = "clear";
    else clearMarks();
  }

  function confirmAsked() {
    const action = asking;
    asking = null;
    if (action === "new-card") createCard();
    else if (action === "clear") clearMarks();
  }

  /** @param {"master" | "both"} mode */
  function openMode(mode) {
    settings.mode = mode;
    saveSettings();
  }

  /**
   * @param {number} row
   * @param {number} col
   */
  function handleCellClick(row, col) {
    // A cell tap is the player side's user gesture — prime the shared
    // <audio> element here too, so "Chờ"/"Kinh" can play on iOS in
    // player-only mode, where the master's buttons are never tapped.
    unlockAudio();
    if (
      typeof navigator !== "undefined" &&
      navigator.vibrate &&
      !prefersReducedMotion()
    ) {
      navigator.vibrate(10);
    }
    if (!grid) return;
    const num = grid[row][col];
    const wasCrossed = crossed[row]?.[col] === true;
    const willBeCrossed = !wasCrossed;
    // Track manual unticks of called numbers so future regen/clear
    // replays skip them. Untracking uncalled numbers would pollute the
    // set with no visible effect — auto-cross only acts on called nums.
    if (num > 0 && masterState.called.includes(num)) {
      if (wasCrossed && !willBeCrossed) manualUnticks.add(num);
      else if (!wasCrossed && willBeCrossed) manualUnticks.delete(num);
    }
    crossed = crossed.map((r, ri) =>
      ri === row ? r.map((v, ci) => (ci === col ? !v : v)) : r
    );
  }

  // Tân Tân physical card: 3 stacked 3x9 mini-cards with these labels
  // (top → bottom). Underlying 9x9 data is unchanged; this is purely
  // visual segmentation.
  const SECTIONS = /** @type {const} */ ([0, 3, 6]);
  const SECTION_LABELS = [
    "Lô tô",
    "TN1 (2014-2017)",
    "Độc-Đỉnh-Điên",
  ];

  // Persistent ring on the section band when any of its 3 rows is
  // waiting on a single number. Reduces reliance on the 5s toast.
  const sectionHasWaiting = $derived(
    SECTIONS.map((startRow) =>
      waitingRows.slice(startRow, startRow + 3).some(Boolean)
    )
  );
</script>

<!-- Always mounted: a live region that appears together with its text is
     often not read out. -->
<p role="status" class="sr-only">
  {#key announcement.id}{announcement.text}{/key}
</p>

<div class="mb-4 flex gap-2 sm:mb-6 sm:justify-center sm:gap-3">
  <button
    type="button"
    onclick={handleGenerate}
    class="btn btn-rose flex-1 px-4 text-[15px] sm:flex-none sm:px-8 sm:text-base"
  >
    Tạo bảng mới
  </button>
  {#if grid}
    <button
      type="button"
      onclick={handleClear}
      class="btn btn-outline px-4 text-[15px] sm:px-6 sm:text-base"
    >
      Xoá đánh dấu
    </button>
  {/if}
</div>

{#if grid}
  <!-- From md up the card is as wide as still lets it fit the window under
       the page header, but never below 400px. -->
  <div
    role="group"
    aria-label="Bảng lô tô"
    class="player-card card-frame mx-auto w-full shadow-xl shadow-slate-200/50 dark:shadow-black/30
           md:max-w-[max(400px,min(100%,(100dvh-340px)*0.75))]"
  >
    {#each SECTIONS as startRow, sectionIdx (sectionIdx)}
      <div
        class="section-label {sectionHasWaiting[sectionIdx] ? 'section-label-waiting' : ''}"
      >
        {SECTION_LABELS[sectionIdx]}
      </div>
      <div class="loto-grid">
        {#each grid.slice(startRow, startRow + 3).flat() as num, idx (idx)}
          {const row = $derived(startRow + Math.floor(idx / 9))}
          {const col = $derived(idx % 9)}
          {const hasNumber = $derived(num > 0)}
          {const isCrossed = $derived(hasNumber && !!crossed[row]?.[col])}
          {const rowComplete = $derived(hasNumber && rowCompleteness[row])}
          {const isWaitingCell = $derived(hasNumber && waitingCells.has(`${row},${col}`))}

          {#if !hasNumber}
            <!-- Empty cell. Dark-mode dim is an overlay div, not a CSS
                 filter, so we don't accidentally create a stacking
                 context on every cell. -->
            <div
              aria-hidden="true"
              class="relative aspect-[3/4] border border-slate-400/50 dark:border-slate-600/40"
              style:background-color="var(--empty-cell-bg)"
            >
              <span
                aria-hidden="true"
                class="hidden dark:block absolute inset-0 bg-black/15 pointer-events-none"
              ></span>
            </div>
          {:else}
            <button
              type="button"
              aria-label="Số {num}{isCrossed ? ', đã đánh dấu' : ''}{isWaitingCell ? ', đang chờ' : ''}"
              aria-pressed={isCrossed}
              onclick={() => handleCellClick(row, col)}
              class="card-cell tan-tan-num relative flex items-center justify-center
                     aspect-[3/4]
                     border border-slate-400/50 dark:border-slate-600/40
                     transition-all select-none cursor-pointer active:scale-90
                     {isWaitingCell ? 'cell-waiting' : ''}
                     {isCrossed
                       ? rowComplete
                         ? 'bg-sky-200 dark:bg-sky-900/60 text-sky-700 dark:text-sky-200'
                         : 'bg-red-50 dark:bg-red-950/40 text-red-700 dark:text-red-300'
                       : 'bg-white dark:bg-slate-800 text-black dark:text-slate-100 hover:bg-rose-50 dark:hover:bg-rose-950/30 hover:text-rose-600 dark:hover:text-rose-400'}"
            >
              {num}
              {#if isCrossed}
                <svg
                  aria-hidden="true"
                  viewBox="0 0 100 100"
                  preserveAspectRatio="none"
                  class="cell-crossed {rowComplete ? 'cell-crossed-win' : ''}"
                >
                  <line x1="0" y1="100" x2="100" y2="0" />
                </svg>
              {/if}
            </button>
          {/if}
        {/each}
      </div>
    {/each}
  </div>
{:else}
  <PlayerEmptyState
    onopenmode={settings.mode === "player" ? openMode : null}
  />
{/if}

{#if toast}
  <!-- Over the page title, clear of the card. Taps pass through it, and the
       live region above carries the text for screen readers. The flex wrapper
       centres it because the toast animation owns `transform`. -->
  <div
    aria-hidden="true"
    class="fixed inset-x-0 top-[calc(env(safe-area-inset-top)+8px)] z-40 flex justify-center px-2 pointer-events-none"
  >
    {#key toast.id}
      <div
        class="flex max-w-full items-baseline gap-2 rounded-full bg-[#fbbf24] px-6 py-2
               text-2xl font-bold text-[#451a03] shadow-lg animate-toast"
      >
        Chờ
        <span class="tan-tan-num text-[2rem]">{toast.text}</span>
      </div>
    {/key}
  </div>
{/if}

{#if asking}
  <ConfirmDialog
    title={asking === "new-card" ? "Đổi bảng khác?" : "Xoá tất cả đánh dấu?"}
    body={asking === "new-card"
      ? "Các ô đã đánh dấu sẽ mất."
      : settings.mode === "both"
        ? "Các số đã xổ sẽ được đánh dấu lại."
        : "Các ô đã đánh dấu sẽ mất."}
    confirmLabel={asking === "new-card" ? "Đổi bảng" : "Xoá"}
    onconfirm={confirmAsked}
    oncancel={() => (asking = null)}
  />
{:else if kinhRow !== null}
  {#key kinhRow}
    <KinhDialog
      rowNumber={kinhRow + 1}
      numbers={kinhNumbers}
      notCalled={kinhNotCalled}
      confetti={kinhConfetti}
      onclose={closeKinh}
    />
  {/key}
{/if}

<style>
  .player-card {
    container-type: inline-size;
  }
  /* Digits follow the card's width at any screen size, scaled by the "Cỡ chữ
     bảng" setting; 9cqw keeps two digits inside a cell (11.1cqw). */
  .card-cell {
    font-size: min(
      calc(max(1.375rem, 6cqw) * var(--board-text-scale, 1)),
      9cqw
    );
  }
  /* Inside the cell: the frame and the neighbouring cells would clip it. */
  .card-cell:focus-visible {
    outline-offset: -4px;
  }
</style>
