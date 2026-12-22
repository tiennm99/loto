<script>
  /**
   * Shown to the caller before any round exists.
   * @module lib/MasterEmptyState
   */
  import { saveSettings, settings } from "#lib/settings-store.svelte.js";

  /** Number, diameter in px, and vertical offset that makes a loose pile. */
  const TOKENS = /** @type {const} */ ([
    [7, 56, 10],
    [23, 72, -8],
    [45, 88, 4],
    [68, 68, -10],
    [90, 60, 12],
  ]);

  function openPlayerCard() {
    settings.mode = "player";
    saveSettings();
  }
</script>

<div class="py-6 text-center">
  <div aria-hidden="true" class="mb-6 flex h-28 items-center justify-center">
    {#each TOKENS as [num, size, dy] (num)}
      <span
        class="token tan-tan-num -mx-1"
        style:width="{size}px"
        style:height="{size}px"
        style:font-size="{size * 0.58}px"
        style:border-width="{size * 0.06}px"
        style:translate="0 {dy}px"
      >
        {num}
      </span>
    {/each}
  </div>
  <p class="text-lg text-slate-600 dark:text-slate-300">
    Nhấn
    <span class="font-bold text-amber-700 dark:text-amber-400">"Ván mới"</span>
    để bắt đầu xổ số
  </p>
  <p class="mt-1.5 text-base text-slate-500 dark:text-slate-400">
    🎤 Đã sẵn sàng
  </p>
  {#if settings.mode === "master"}
    <button type="button" onclick={openPlayerCard} class="btn btn-outline mt-8">
      Chơi bằng bảng lô tô
    </button>
  {/if}
</div>
