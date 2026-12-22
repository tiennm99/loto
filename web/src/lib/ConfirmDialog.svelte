<script>
  /**
   * In-app replacement for `window.confirm()`: same theme as the rest of the
   * app, named buttons instead of OK/Cancel, and closable with Escape, the
   * backdrop or the back gesture (all of which mean "cancel").
   *
   * Render it only while open: `{#if asking}<ConfirmDialog … />{/if}`.
   * @module lib/ConfirmDialog
   */
  import { focusTrap } from "#lib/focus-trap.js";
  import { pushOverlay } from "#lib/overlay-history.js";

  /**
   * @typedef {Object} Props
   * @property {string} title
   * @property {string} [body]
   * @property {string} confirmLabel
   * @property {string} [cancelLabel]
   * @property {"rose" | "amber"} [tone] - colour role of the confirm button
   * @property {() => void} onconfirm
   * @property {() => void} oncancel
   */
  /** @type {Props} */
  let {
    title,
    body = "",
    confirmLabel,
    cancelLabel = "Thôi",
    tone = "rose",
    onconfirm,
    oncancel,
  } = $props();

  const uid = $props.id();

  /** @type {HTMLButtonElement | null} */
  let cancelButton = $state(null);

  $effect(() => {
    // focusTrap focuses the container; move on to the safe choice so Enter
    // right after opening never destroys anything.
    cancelButton?.focus();
    const dispose = pushOverlay(() => oncancel());
    // Capture phase plus stopImmediatePropagation: an overlay underneath
    // (Settings) also listens for Escape on window and must stay open.
    /** @param {KeyboardEvent} e */
    const onKey = (e) => {
      if (e.key !== "Escape") return;
      e.stopImmediatePropagation();
      oncancel();
    };
    window.addEventListener("keydown", onKey, true);
    return () => {
      window.removeEventListener("keydown", onKey, true);
      dispose();
    };
  });
</script>

<div
  role="alertdialog"
  aria-modal="true"
  aria-labelledby="{uid}-title"
  aria-describedby={body ? `${uid}-body` : undefined}
  {@attach focusTrap}
  class="fixed inset-0 z-[70] flex items-center justify-center bg-black/60 px-4
         text-left animate-fade-in focus:outline-none"
>
  <div aria-hidden="true" onclick={() => oncancel()} class="absolute inset-0"></div>
  <div
    class="relative w-full max-w-sm rounded-3xl bg-white dark:bg-slate-800 p-6 shadow-2xl animate-pop-in"
  >
    <h2
      id="{uid}-title"
      class="text-xl font-bold text-slate-800 dark:text-slate-100"
    >
      {title}
    </h2>
    {#if body}
      <p id="{uid}-body" class="mt-2 text-base text-slate-600 dark:text-slate-300">
        {body}
      </p>
    {/if}
    <div class="mt-6 flex gap-3">
      <button
        type="button"
        bind:this={cancelButton}
        onclick={() => oncancel()}
        class="btn btn-outline flex-1"
      >
        {cancelLabel}
      </button>
      <button
        type="button"
        onclick={() => onconfirm()}
        class="btn flex-1 {tone === 'amber' ? 'btn-amber' : 'btn-rose'}"
      >
        {confirmLabel}
      </button>
    </div>
  </div>
</div>
