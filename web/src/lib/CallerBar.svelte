<script>
  /**
   * The one place to draw a number, or to start and stop auto-call. Docked to
   * the bottom edge on phones, where it also repeats the latest number so the
   * host can stay on the player card; sticky at the top of the caller column
   * in the side-by-side layout.
   * @module lib/CallerBar
   */
  import AutoCountdown from "#lib/AutoCountdown.svelte";

  /**
   * @typedef {Object} Props
   * @property {number | null} number
   * @property {number} calledCount
   * @property {boolean} autoEnabled
   * @property {boolean} autoRunning - started by the host, even while held
   * @property {boolean} autoHeld    - an overlay is holding auto-call back
   * @property {number} autoSpeed    - seconds per number
   * @property {number} tickKey      - bump to reset the countdown
   * @property {() => void} ondraw
   * @property {() => void} ontoggle
   */
  /** @type {Props} */
  let {
    number,
    calledCount,
    autoEnabled,
    autoRunning,
    autoHeld,
    autoSpeed,
    tickKey,
    ondraw,
    ontoggle,
  } = $props();
</script>

<div class="bar z-30 border-t border-slate-300 dark:border-slate-700">
  <div class="mx-auto flex max-w-2xl items-center gap-2">
    <div class="flex items-center gap-2 wide:hidden">
      <span
        aria-hidden="true"
        class="token tan-tan-num h-12 w-12 text-[1.75rem]"
      >
        {number ?? "–"}
      </span>
      <span
        class="tan-tan-num text-xl tracking-normal text-slate-700 dark:text-slate-200
               {autoRunning ? 'max-[359px]:hidden' : ''}"
      >
        {calledCount}/90
      </span>
    </div>
    {#if autoRunning}
      <AutoCountdown
        running={!autoHeld}
        duration={autoSpeed}
        {tickKey}
      />
    {/if}
    <button
      type="button"
      onclick={autoEnabled ? ontoggle : ondraw}
      class="btn ml-auto min-h-[52px] min-w-40 max-w-sm flex-1 text-xl wide:max-w-none
             {autoRunning ? 'btn-rose' : 'btn-sky'}"
    >
      {#if !autoEnabled}
        Xổ số
      {:else if autoRunning}
        Dừng
      {:else}
        Bắt đầu
      {/if}
    </button>
  </div>
</div>

<style>
  .bar {
    position: fixed;
    inset: auto 0 0;
    padding: 10px calc(12px + env(safe-area-inset-right))
      calc(10px + env(safe-area-inset-bottom))
      calc(12px + env(safe-area-inset-left));
    background-color: var(--background);
  }
  /* Same condition as the `wide:` variant in app.css. */
  @media (min-width: 64rem),
    (min-width: 40rem) and (max-height: 31.25rem) and (orientation: landscape) {
    .bar {
      position: sticky;
      inset: env(safe-area-inset-top) auto auto;
      padding: 8px 0;
      border-top-width: 0;
    }
  }
</style>
