<script>
  /**
   * "Kinh!" dialog: shows the completed row's five numbers large enough to
   * read out to the caller, who checks them against the called numbers.
   *
   * Render it only while open. Closes by button, backdrop, Escape or the
   * back gesture.
   * @module lib/KinhDialog
   */
  import { confettiPieces } from "#lib/confetti.js";
  import { focusTrap } from "#lib/focus-trap.js";
  import { pushOverlay } from "#lib/overlay-history.js";

  /**
   * @typedef {Object} Props
   * @property {number} rowNumber - 1-based row on the card
   * @property {number[]} numbers - the row's five numbers, left to right
   * @property {number[] | null} notCalled - numbers of the row the caller has
   *   not drawn; null when this device is not the caller and cannot know
   * @property {boolean} confetti
   * @property {() => void} onclose
   */
  /** @type {Props} */
  let { rowNumber, numbers, notCalled, confetti, onclose } = $props();

  const uid = $props.id();

  const CONFETTI = confettiPieces(12);
  // Lantern, bamboo and chopsticks make it a Vietnamese fair, not a generic
  // party.
  const CONFETTI_EMOJI = ["🎊", "✨", "🎉", "🥳", "🥢", "🎋", "🏮"];

  $effect(() => {
    const dispose = pushOverlay(() => onclose());
    /** @param {KeyboardEvent} e */
    const onKey = (e) => {
      if (e.key === "Escape") onclose();
    };
    window.addEventListener("keydown", onKey);
    return () => {
      window.removeEventListener("keydown", onKey);
      dispose();
    };
  });
</script>

{#if confetti}
  <!-- Above the dialog, so the pieces fall in front of the backdrop. -->
  <div
    aria-hidden="true"
    class="fixed inset-0 z-[60] pointer-events-none overflow-hidden"
  >
    {#each CONFETTI as piece, i (i)}
      <span
        class="confetti"
        style:--x="{piece.x}%"
        style:--delay="{piece.delay}ms"
        style:--duration="{piece.duration}ms"
        style:--drift="{piece.drift}vw"
        style:--rot="{(i * 67) % 360}deg"
        style:--size="{(1.5 + ((i * 13) % 11) / 10).toFixed(2)}rem"
      >
        {CONFETTI_EMOJI[i % CONFETTI_EMOJI.length]}
      </span>
    {/each}
  </div>
{/if}

<div
  role="dialog"
  aria-modal="true"
  aria-labelledby="{uid}-title {uid}-row"
  aria-describedby="{uid}-body"
  {@attach focusTrap}
  class="fixed inset-0 z-50 overflow-y-auto bg-black/60 animate-fade-in focus:outline-none"
>
  <!-- min-h-full centres the panel and still lets it scroll on a phone held
       sideways. -->
  <div class="relative flex min-h-full items-center justify-center px-4 pt-10 pb-4">
    <div aria-hidden="true" onclick={() => onclose()} class="absolute inset-0"></div>
    <div
      class="relative w-full max-w-sm rounded-3xl bg-white dark:bg-slate-800 px-6 pt-8 pb-6
             text-center shadow-2xl animate-pop-in"
    >
      <div
        aria-hidden="true"
        class="absolute -top-8 left-1/2 -translate-x-1/2 text-5xl leading-none animate-bounce-slow"
      >
        🎉
      </div>
      <div aria-hidden="true" class="absolute top-4 left-5 text-2xl animate-spin-slow">✨</div>
      <div aria-hidden="true" class="absolute top-4 right-5 text-2xl animate-spin-slow-reverse">
        🎊
      </div>

      <h2
        id="{uid}-title"
        class="text-[3.5rem] leading-[1.15] font-bold text-amber-700 dark:text-amber-400"
      >
        Kinh!
      </h2>
      <p id="{uid}-row" class="text-xl font-bold text-slate-800 dark:text-slate-100">
        Hàng {rowNumber}
      </p>

      <div id="{uid}-body">
        <div class="mt-4 flex justify-center gap-1 sm:gap-2">
          {#each numbers as num (num)}
            <span
              class="token tan-tan-num w-10 h-10 text-2xl sm:w-12 sm:h-12 sm:text-[1.75rem]
                     {notCalled?.includes(num) ? 'not-called' : ''}"
            >
              {num}
            </span>
          {/each}
        </div>
        <p class="mt-3 text-base text-slate-700 dark:text-slate-200">
          Đọc 5 số này cho quản trò
        </p>
        {#if notCalled?.length === 0}
          <p class="mt-1 text-base font-bold text-sky-700 dark:text-sky-300">
            Đã xổ đủ 5 số ✓
          </p>
        {:else if notCalled}
          <p class="mt-1 text-base font-bold text-red-700 dark:text-red-300">
            Chưa xổ: {notCalled.join(", ")}
          </p>
        {/if}
        <p class="mt-1 text-sm text-slate-600 dark:text-slate-300">
          Hãy hô to "Kinh!" 🎶
        </p>
      </div>

      <button type="button" onclick={() => onclose()} class="btn btn-rose mt-5 px-8">
        Tuyệt vời! 🥳
      </button>
    </div>
  </div>
</div>

<style>
  /* A number the caller has not drawn: no solid disc, like an uncalled
     number on the host board. */
  .not-called {
    --token-bg: transparent;
    --token-ring: #b91c1c;
    --token-text: #b91c1c;
    border-style: dashed;
  }
  :global(.dark) .not-called {
    --token-ring: #fca5a5;
    --token-text: #fca5a5;
  }
</style>
