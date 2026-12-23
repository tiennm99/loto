<script>
  /**
   * "Số vừa xổ": the latest number as a large token plus the round's totals.
   * Its height is the same before the first draw, during the round and after
   * the last number, so nothing below it moves.
   * @module lib/CallerHero
   */

  /**
   * @typedef {Object} Props
   * @property {number | null} number  - latest number, null before the first draw
   * @property {number} calledCount
   * @property {number} remainingCount
   * @property {number | null} autoSpeed - seconds per number, null when auto-call is off
   * @property {number} drawKey  - changes on each draw; 0 until this page has drawn
   * @property {boolean} split   - large stacked variant for the two-column layout
   * @property {HTMLElement | null} [element]     - the token, for scrolling
   * @property {HTMLElement | null} [doneElement] - end-of-round message, for focus
   */
  /** @type {Props} */
  let {
    number,
    calledCount,
    remainingCount,
    autoSpeed,
    drawKey,
    split,
    element = $bindable(null),
    doneElement = $bindable(null),
  } = $props();
</script>

<div class={["hero", { split }]}>
  <!-- Mounted before the first draw: a live region that appears together with
       its text is often not announced. -->
  <div role="status" aria-atomic="true" bind:this={element} class="flex-none">
    {#if number !== null}
      <span class="sr-only">Số vừa xổ: {number}</span>
    {/if}
    {#key drawKey}
      <div
        aria-hidden="true"
        class="hero-token token tan-tan-num {drawKey > 0
          ? 'animate-token-drop'
          : ''}"
      >
        {number ?? "–"}
      </div>
    {/key}
  </div>

  <div class="hero-text text-slate-600 dark:text-slate-300">
    <p aria-hidden="true" class="hero-label text-base font-bold">Số vừa xổ</p>
    {#if remainingCount === 0}
      <p
        bind:this={doneElement}
        tabindex="-1"
        class="rounded-md text-base font-bold text-slate-700 dark:text-slate-200"
      >
        <span
          class="block text-2xl leading-8 text-amber-700 dark:text-amber-400"
        >
          Hết số!
        </span>
        Đã xổ đủ 90 số
      </p>
    {:else}
      <p
        class="text-2xl leading-8 font-bold whitespace-nowrap text-slate-800 dark:text-slate-100"
      >
        Đã xổ <span class="tan-tan-num text-[1.75rem] tracking-normal"
          >{calledCount}/90</span
        >
      </p>
      <p class="text-base">
        Còn lại <span class="tan-tan-num text-lg tracking-normal"
          >{remainingCount}</span
        >
      </p>
      {#if autoSpeed !== null}
        <p class="text-base">Tự động: {autoSpeed}s/số</p>
      {/if}
    {/if}
  </div>
</div>

<style>
  .hero {
    --d: 112px;
    display: flex;
    align-items: center;
    gap: 20px;
    /* The text beside the token never exceeds this. */
    min-height: var(--d);
  }
  .hero-token {
    display: flex;
    width: var(--d);
    height: var(--d);
    border-width: calc(var(--d) * 0.055);
    font-size: calc(var(--d) * 0.6);
  }
  @media (min-width: 40rem) and (min-height: 31.26rem) {
    .hero {
      --d: 144px;
    }
  }
  /* Phone held sideways: too short to stack, so the text stays beside. */
  @media (min-width: 40rem) and (max-height: 31.25rem) and (orientation: landscape) {
    .hero.split {
      /* The recent draws below still fit a 390px high screen. */
      --d: 136px;
      gap: 16px;
    }
  }
  @media (min-width: 64rem) and (min-height: 31.26rem) {
    .hero.split {
      /* The height term keeps the recent draws on screen on short laptops. */
      --d: clamp(160px, min(24vw, 100dvh - 504px), 440px);
      flex-direction: column;
      gap: 12px;
      text-align: center;
    }
  }
</style>
