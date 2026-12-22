<script>
  /**
   * Cờ dây — the string of pennants over a fair stall. Purely decorative,
   * flat and static. Each repeat is one swag of four pennants, tiled across
   * whatever width the parent gives it.
   * @module lib/Bunting
   */
  const SWAGS = [...Array(24).keys()];
  /** x of each pennant's left edge, the sag of the string there, and its fill. */
  const PENNANTS = /** @type {const} */ ([
    [3, 5, "fill-rose-600 dark:fill-rose-400"],
    [28, 9, "fill-amber-400"],
    [53, 9, "fill-sky-600 dark:fill-sky-400"],
    [78, 5, "fill-white stroke-slate-300 dark:fill-slate-700 dark:stroke-slate-600"],
  ]);
</script>

<div
  aria-hidden="true"
  class="pointer-events-none flex h-5 justify-center overflow-hidden sm:h-9"
>
  {#each SWAGS as i (i)}
    <svg viewBox="0 0 100 30" class="h-full w-auto flex-none">
      <path
        d="M0 2 Q50 16 100 2"
        fill="none"
        stroke-width="1.5"
        class="stroke-slate-400 dark:stroke-slate-500"
      />
      {#each PENNANTS as [x, y, color] (x)}
        <path d="M{x} {y} h19 l-9.5 18 z" class={color} />
      {/each}
    </svg>
  {/each}
</div>
