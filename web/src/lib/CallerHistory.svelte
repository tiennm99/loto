<script>
  /**
   * Every drawn number in draw order, behind a toggle. Sits below the board,
   * because it grows with each draw.
   * @module lib/CallerHistory
   */

  /** @type {{ called: number[] }} */
  let { called } = $props();

  const uid = $props.id();
  let open = $state(false);
</script>

<div class="mt-3">
  <button
    type="button"
    aria-expanded={open}
    aria-controls="{uid}-list"
    onclick={() => (open = !open)}
    class="flex min-h-12 w-full items-center gap-2 rounded-lg px-1 text-left text-base
           font-bold text-slate-700 dark:text-slate-200"
  >
    <span>Thứ tự đã xổ:</span>
    <span class="font-normal">{called.length} số</span>
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2.5"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
      class="ml-auto h-6 w-6 transition-transform motion-reduce:transition-none
             {open ? 'rotate-180' : ''}"
    >
      <path d="M6 9l6 6 6-6" />
    </svg>
  </button>
  <ol id="{uid}-list" hidden={!open} class="flex-wrap gap-1.5 pt-1 pb-2 {open ? 'flex' : ''}">
    {#each called as num (num)}
      <li class="token tan-tan-num h-9 w-9 border-2 text-xl">{num}</li>
    {/each}
  </ol>
</div>
