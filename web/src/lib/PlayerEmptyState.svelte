<script>
  /**
   * First screen before a card exists: a sample of the printed card, the
   * hint to create one, and ways to the caller for whoever runs the game.
   * @module lib/PlayerEmptyState
   */

  /**
   * @typedef {Object} Props
   * @property {((mode: "master" | "both") => void) | null} onopenmode - null
   *   hides the links to the modes with a caller
   */
  /** @type {Props} */
  let { onopenmode } = $props();

  /** One section of a valid card: five numbers per row, each in its tens column. */
  const SAMPLE = [
    [3, 0, 21, 0, 45, 0, 67, 0, 82],
    [0, 12, 0, 34, 0, 56, 0, 70, 88],
    [8, 17, 0, 0, 48, 0, 69, 78, 0],
  ].flat();
  const SLASHED = [34, 69];
</script>

{#snippet card(/** @type {boolean} */ printed)}
  <div class="card-frame bg-white dark:bg-slate-800 shadow-lg shadow-slate-900/10 dark:shadow-black/40">
    <div class="section-label">
      <span class={printed ? "" : "invisible"}>Lô tô</span>
    </div>
    <div class="loto-grid">
      {#each SAMPLE as num, i (i)}
        <div
          class="tan-tan-num relative flex aspect-[3/4] items-center justify-center
                 border border-slate-400/50 dark:border-slate-600/40 text-[1.125rem]
                 {printed && SLASHED.includes(num)
                   ? 'bg-red-50 dark:bg-red-950/40 text-red-700 dark:text-red-300'
                   : 'text-black dark:text-slate-100'}"
          style:background-color={num ? undefined : "var(--empty-cell-bg)"}
        >
          {#if !num}
            <span class="hidden dark:block absolute inset-0 bg-black/15"></span>
          {:else if printed}
            {num}
            {#if SLASHED.includes(num)}
              <svg class="cell-crossed" viewBox="0 0 100 100" preserveAspectRatio="none">
                <line x1="0" y1="100" x2="100" y2="0" />
              </svg>
            {/if}
          {/if}
        </div>
      {/each}
    </div>
  </div>
{/snippet}

<div class="py-6 text-center">
  <div
    aria-hidden="true"
    class="relative mx-auto mb-10 mt-2 w-full max-w-[280px] pointer-events-none select-none"
  >
    <div class="absolute inset-0 rotate-[4deg]">{@render card(false)}</div>
    <div class="relative -rotate-[3deg]">{@render card(true)}</div>
  </div>
  <p class="text-base text-slate-700 dark:text-slate-200">
    Nhấn
    <span class="font-bold text-rose-600 dark:text-rose-400">"Tạo bảng mới"</span>
    để bắt đầu chơi
  </p>
  <p class="mt-1.5 text-sm text-slate-600 dark:text-slate-300">
    🎫 Chúc cả nhà một ván vui vẻ
  </p>
  {#if onopenmode}
    <div class="mt-8 flex flex-col items-center gap-3">
      <button
        type="button"
        onclick={() => onopenmode("master")}
        class="btn btn-outline text-[15px] sm:text-base"
      >
        Bạn là quản trò? Mở bảng xổ số
      </button>
      <button
        type="button"
        onclick={() => onopenmode("both")}
        class="btn btn-outline text-[15px] sm:text-base"
      >
        Chơi cả hai trên một máy
      </button>
    </div>
  {/if}
</div>
