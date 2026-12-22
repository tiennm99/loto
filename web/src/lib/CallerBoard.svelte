<script module>
  /**
   * 11x9 board, aligned by ones-digit. Row = ones digit, col = tens digit.
   * Col 0 holds 1..9, col 8 holds 80..90 (90 sits alone in row 10 col 8).
   * Empty slots = 0.
   * @returns {number[][]}
   */
  function buildBoard() {
    /** @type {number[][]} */
    const board = [];
    for (let row = 0; row < 11; row++) {
      /** @type {number[]} */
      const cells = [];
      for (let col = 0; col < 9; col++) {
        let num = 0;
        if (row === 10) {
          if (col === 8) num = 90;
        } else if (row === 0) {
          if (col > 0) num = col * 10;
        } else {
          num = col === 0 ? row : col * 10 + row;
        }
        cells.push(num);
      }
      board.push(cells);
    }
    return board;
  }

  const BOARD_FLAT = Object.freeze(buildBoard().flat());
</script>

<script>
  /**
   * The host's 11x9 tracking board: which numbers are out, and in what order.
   * @module lib/CallerBoard
   */

  /**
   * @typedef {Object} Props
   * @property {number[]} called   - drawn numbers in draw order
   * @property {number} textScale  - "Cỡ chữ bảng" multiplier
   */
  /** @type {Props} */
  let { called, textScale } = $props();

  // Map number -> 1-based draw order for fast Kinh! verification.
  const callOrder = $derived(new Map(called.map((n, i) => [n, i + 1])));
  const lastCalled = $derived(called.at(-1));
  // Larger digits need a larger disc, or the size cap in .master-num would
  // make "Lớn" and "Rất lớn" look the same.
  const wideToken = $derived(textScale > 1);
</script>

<!-- isolate: the latest cell is raised over its neighbours only, never over
     the caller bar or a dialog. -->
<div
  class="isolate overflow-hidden rounded-2xl border border-slate-300 dark:border-slate-700"
>
  <div class="master-grid" role="list" aria-label="Bảng theo dõi số đã xổ">
    {#each BOARD_FLAT as num, idx (idx)}
      {#if num === 0}
        <div
          aria-hidden="true"
          style:background-color="var(--empty-cell-bg)"
          class="aspect-square border-r border-b border-slate-200 dark:border-slate-700"
        ></div>
      {:else}
        {const order = $derived(callOrder.get(num))}
        {const isCalled = $derived(order !== undefined)}
        {const isLast = $derived(num === lastCalled)}
        <div
          role="listitem"
          aria-label={isCalled ? `${num}, đã xổ thứ ${order}` : `${num}, chưa xổ`}
          class="master-cell relative flex aspect-square items-center justify-center
                 border-r border-b border-slate-200 dark:border-slate-700
                 bg-white dark:bg-slate-800 select-none
                 {isLast ? 'z-10' : ''}"
        >
          {#if isCalled}
            <span
              class="master-num tan-tan-num token
                     {wideToken ? 'h-[92%] w-[92%]' : 'h-[82%] w-[82%]'}
                     {isLast
                       ? 'ring-3 ring-red-500 dark:ring-red-400'
                       : ''}"
            >
              {num}
            </span>
            <span
              class="order-badge tan-tan-num absolute top-0 right-0 rounded-bl-md rounded-tr-sm
                     bg-white dark:bg-slate-800 px-0.5
                     text-[10px] sm:pb-0.5 sm:text-sm text-slate-600 dark:text-slate-300"
            >
              {order}
            </span>
          {:else}
            <span class="master-num tan-tan-num text-slate-500 dark:text-slate-400">
              {num}
            </span>
          {/if}
        </div>
      {/if}
    {/each}
  </div>
</div>

<style>
  /* On the narrowest phones a full-size badge would cover the token's second
     digit. */
  @container (max-width: 36px) {
    .order-badge {
      padding: 0 1px;
      font-size: 8px;
    }
  }
</style>
