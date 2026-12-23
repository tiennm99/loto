<script>
  import { VOICES } from "#lib/audio-manifest.js";
  import { setCallerPaused } from "#lib/caller-signals.svelte.js";
  import ConfirmDialog from "#lib/ConfirmDialog.svelte";
  import { focusTrap } from "#lib/focus-trap.js";
  import { pushOverlay } from "#lib/overlay-history.js";
  import {
    BOARD_TEXT_SCALES,
    resetSettings,
    saveSettings,
    settings,
  } from "#lib/settings-store.svelte.js";
  import { clearAudioCache } from "#lib/voice.js";

  let open = $state(false);
  let confirmingReset = $state(false);

  /**
   * Move the overlay host out of the page header, so the header's centred
   * text and stacking order never reach the dialogs.
   * @param {HTMLElement} node
   */
  function toBody(node) {
    document.body.append(node);
    return () => node.remove();
  }

  // Office "Standard Colors" palette (10 swatches). Default is Purple — index 9.
  const PRESETS = /** @type {const} */ ([
    ["#C00000", "Đỏ đậm"],
    ["#FF0000", "Đỏ"],
    ["#FFC000", "Cam"],
    ["#FFFF00", "Vàng"],
    ["#92D050", "Xanh lá nhạt"],
    ["#00B050", "Xanh lá"],
    ["#00B0F0", "Xanh dương nhạt"],
    ["#0070C0", "Xanh dương"],
    ["#002060", "Xanh đậm"],
    ["#7030A0", "Tím"],
  ]);

  const THEMES = /** @type {const} */ ([
    ["auto", "Tự động"],
    ["light", "Sáng"],
    ["dark", "Tối"],
  ]);

  // Parallel to BOARD_TEXT_SCALES.
  const BOARD_TEXT_SCALE_LABELS = /** @type {const} */ ([
    "Nhỏ",
    "Vừa",
    "Lớn",
    "Rất lớn",
  ]);

  const MODES = /** @type {const} */ ([
    ["player", "Người chơi"],
    ["master", "Quản trò"],
    ["both", "Cả hai"],
  ]);

  const MODE_HINTS = /** @type {const} */ ({
    player: "Chỉ bảng người chơi",
    master: "Chỉ bảng quản trò (xổ số, theo dõi)",
    both: "Cả hai bảng — quản trò tự đánh dấu cho người chơi",
  });

  // Every pick-one button. The 2px border is always there, so selecting
  // never shifts the layout.
  const CHOICE =
    "min-h-11 rounded-xl border-2 px-2 py-2 text-sm leading-tight font-bold transition-colors";
  const CHOICE_ON =
    "border-rose-600 dark:border-rose-400 bg-rose-50 dark:bg-rose-950/40 text-rose-700 dark:text-rose-300";
  const CHOICE_OFF =
    "border-slate-200 dark:border-slate-600 text-slate-600 dark:text-slate-300 hover:border-slate-300 dark:hover:border-slate-500";
  const LEGEND = "mb-2 text-base font-bold text-slate-800 dark:text-slate-100";
  const HINT = "mt-2 text-sm text-slate-600 dark:text-slate-300";

  /** @param {string} hex */
  function pickColor(hex) {
    settings.emptyCellColor = hex;
    saveSettings();
  }

  function onPickerInput(/** @type {Event} */ e) {
    settings.emptyCellColor = /** @type {HTMLInputElement} */ (
      e.currentTarget
    ).value;
    saveSettings();
  }

  /** @param {"auto"|"light"|"dark"} t */
  function pickTheme(t) {
    settings.theme = t;
    saveSettings();
  }

  /** @param {number} s */
  function pickBoardTextScale(s) {
    settings.boardTextScale = s;
    saveSettings();
  }

  /** @param {"player"|"master"|"both"} m */
  function pickMode(m) {
    settings.mode = m;
    saveSettings();
  }

  function toggleAuto() {
    settings.autoCallEnabled = !settings.autoCallEnabled;
    saveSettings();
  }

  function onSpeedInput(/** @type {Event} */ e) {
    const n = Number(
      /** @type {HTMLInputElement} */ (e.currentTarget).value,
    );
    if (Number.isInteger(n) && n >= 1 && n <= 10) {
      settings.autoCallSpeed = n;
      saveSettings();
    }
  }

  function toggleVoiceMaster() {
    settings.voiceEnabledMaster = !settings.voiceEnabledMaster;
    saveSettings();
  }

  function toggleVoicePlayer() {
    settings.voiceEnabledPlayer = !settings.voiceEnabledPlayer;
    saveSettings();
  }

  function toggleVoiceWaitingNumber() {
    settings.voiceWaitingNumber = !settings.voiceWaitingNumber;
    saveSettings();
  }

  /** @param {string} id */
  function pickVoice(id) {
    if (settings.voice !== id) clearAudioCache();
    settings.voice = id;
    saveSettings();
  }

  function confirmReset() {
    confirmingReset = false;
    clearAudioCache();
    resetSettings();
  }

  function close() {
    open = false;
  }

  // Escape-to-close while open. Window listener avoids relying on focus
  // staying inside the modal — the dialog div may not receive keydown
  // when the trigger button still holds focus on initial open. The history
  // sentinel makes the Android back gesture close the sheet rather than
  // leave the app. The reset confirmation handles its own Escape first.
  $effect(() => {
    if (!open) return;
    // Auto-call must not draw numbers nobody can see behind the sheet.
    setCallerPaused(true);
    const dispose = pushOverlay(close);
    /** @param {KeyboardEvent} e */
    const onKey = (e) => {
      if (e.key === "Escape") close();
    };
    window.addEventListener("keydown", onKey);
    return () => {
      window.removeEventListener("keydown", onKey);
      // No-op when back already popped the sentinel; pops it otherwise.
      dispose();
      setCallerPaused(false);
    };
  });
</script>

<button
  type="button"
  aria-label="Cài đặt"
  title="Cài đặt"
  onclick={() => (open = true)}
  class="inline-flex items-center justify-center w-11 h-11 rounded-full
         border border-slate-300 dark:border-slate-600
         bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-200
         hover:bg-slate-100 dark:hover:bg-slate-700 transition-colors"
>
  <svg
    xmlns="http://www.w3.org/2000/svg"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    class="w-6 h-6"
    aria-hidden="true"
  >
    <circle cx="12" cy="12" r="3"></circle>
    <path
      d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h0a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51h0a1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v0a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"
    ></path>
  </svg>
</button>

{#snippet switchRow(
  /** @type {string} */ label,
  /** @type {boolean} */ isOn,
  /** @type {() => void} */ onToggle,
)}
  <!-- The whole row is the switch, so tapping the label also toggles. -->
  <button
    type="button"
    role="switch"
    aria-checked={isOn}
    onclick={onToggle}
    class="flex min-h-12 w-full items-center justify-between gap-3 rounded-xl border-2
           border-slate-200 dark:border-slate-600 px-3 py-2 text-left
           hover:border-slate-300 dark:hover:border-slate-500 transition-colors"
  >
    <span class="text-base text-slate-700 dark:text-slate-200">{label}</span>
    <span
      aria-hidden="true"
      class="relative inline-block h-7 w-12 flex-none rounded-full transition-colors
             {isOn ? 'bg-sky-600' : 'bg-slate-300 dark:bg-slate-600'}"
    >
      <span
        class="absolute top-0.5 left-0.5 h-6 w-6 rounded-full bg-white transition-transform
               {isOn ? 'translate-x-5' : 'translate-x-0'}"
      ></span>
    </span>
  </button>
{/snippet}

<div {@attach toBody} class="contents text-left">
  {#if open}
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="settings-title"
      {@attach focusTrap}
      class="fixed inset-0 z-50 flex items-end justify-center bg-black/60
             focus:outline-none animate-fade-in sm:items-center sm:px-4"
    >
      <!-- Backdrop: click-to-close, hidden from a11y tree. Window-level
           Escape handler in $effect covers keyboard close. -->
      <div aria-hidden="true" onclick={close} class="absolute inset-0"></div>
      <!-- Phones: a sheet docked to the bottom edge, within thumb reach.
           From `sm` up: a centred dialog. Only the middle part scrolls, so
           the title and "Xong" are always visible. -->
      <div
        class="panel relative flex max-h-[88dvh] w-full flex-col rounded-t-3xl
               bg-white dark:bg-slate-800 shadow-2xl sm:max-w-md sm:rounded-3xl"
      >
        <h2
          id="settings-title"
          class="flex-none px-5 pt-5 pb-3 text-2xl font-bold sm:px-6
                 text-slate-800 dark:text-slate-100"
        >
          Cài đặt
        </h2>

        <div
          class="min-h-0 flex-1 space-y-6 overflow-y-auto overscroll-contain
                 px-5 pt-1 pb-6 sm:px-6"
        >
          <fieldset>
            <legend class={LEGEND}>Chế độ hiển thị</legend>
            <div class="grid grid-cols-3 gap-2">
              {#each MODES as [v, label] (v)}
                {const selected = $derived(settings.mode === v)}
                <button
                  type="button"
                  aria-pressed={selected}
                  onclick={() => pickMode(v)}
                  class="flex flex-col items-center justify-center gap-1.5 {CHOICE}
                         {selected ? CHOICE_ON : CHOICE_OFF}"
                >
                  <span class="flex h-6 items-center">
                    {#if v === "player"}
                      <svg viewBox="0 0 24 16" class="w-7 h-5" fill="none" stroke="currentColor" stroke-width="1.5" aria-hidden="true">
                        <rect x="1" y="1" width="22" height="14" rx="1.5" />
                        <path d="M1 6h22M1 11h22M8 1v14M16 1v14" />
                      </svg>
                    {:else if v === "master"}
                      <svg viewBox="0 0 24 24" class="w-6 h-6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" aria-hidden="true">
                        <path d="M3 11l14-6v14L3 13z" />
                        <path d="M3 11v2" />
                        <path d="M19 8a4 4 0 0 1 0 8" />
                      </svg>
                    {:else}
                      <!-- "Both": mini grid (player) + mini megaphone (master)
                           side-by-side, so the glyph reads as the two roles
                           combined rather than two stacked windows. -->
                      <svg viewBox="0 0 28 16" class="w-7 h-5" fill="none" stroke="currentColor" stroke-width="1.5" aria-hidden="true">
                        <rect x="1" y="2" width="11" height="12" rx="1" />
                        <path d="M1 6h11M1 10h11M5 2v12M9 2v12" />
                        <path d="M16 6l9-3v10l-9-3z" stroke-linejoin="round" />
                        <path d="M16 6v4" />
                      </svg>
                    {/if}
                  </span>
                  <span>{label}</span>
                </button>
              {/each}
            </div>
            <p class={HINT}>{MODE_HINTS[settings.mode]}</p>
          </fieldset>

          <!-- Only relevant when the master panel is visible. -->
          {#if settings.mode !== "player"}
            <fieldset>
              <legend class={LEGEND}>Tự động xổ</legend>
              {@render switchRow("Tự xổ số", settings.autoCallEnabled, toggleAuto)}
              {#if settings.autoCallEnabled}
                <label class="mt-3 block">
                  <span class="text-base text-slate-700 dark:text-slate-200">
                    Tốc độ: <strong class="tabular-nums"
                      >{settings.autoCallSpeed}</strong
                    > giây/số
                  </span>
                  <input
                    type="range"
                    min="1"
                    max="10"
                    step="1"
                    value={settings.autoCallSpeed}
                    oninput={onSpeedInput}
                    aria-label="Tốc độ tự động xổ"
                    aria-valuetext="{settings.autoCallSpeed} giây mỗi số"
                    class="-mb-3 h-11 w-full accent-rose-600 dark:accent-rose-400"
                  />
                </label>
              {/if}
            </fieldset>
          {/if}

          <fieldset>
            <legend class={LEGEND}>Âm thanh</legend>
            <div class="space-y-2">
              {#if settings.mode !== "player"}
                {@render switchRow("Quản trò đọc số", settings.voiceEnabledMaster, toggleVoiceMaster)}
                {#if settings.mode === "both"}
                  <p class="{HINT} mb-3">Đọc số đã xổ + báo Chờ/Kinh.</p>
                {/if}
              {/if}

              <!-- In "both" mode the caller's switch covers Chờ/Kinh too, so
                   this one would have no effect while that is on. -->
              {#if settings.mode === "player" || (settings.mode === "both" && !settings.voiceEnabledMaster)}
                {@render switchRow("Báo Chờ / Kinh", settings.voiceEnabledPlayer, toggleVoicePlayer)}
                {#if settings.voiceEnabledPlayer && settings.mode !== "both"}
                  {@render switchRow("Đọc thêm số đang chờ", settings.voiceWaitingNumber, toggleVoiceWaitingNumber)}
                  <p class={HINT}>
                    Tắt: chỉ nói "Chờ". Bật: nói cả số, ví dụ "Chờ 42".
                  </p>
                {/if}
              {/if}
            </div>

            {#if VOICES.length > 1}
              <p
                id="settings-voice"
                class="mt-4 mb-2 text-base text-slate-700 dark:text-slate-200"
              >
                Giọng đọc
              </p>
              <div
                role="group"
                aria-labelledby="settings-voice"
                class="grid grid-cols-2 gap-2"
              >
                {#each VOICES as v (v.id)}
                  {const selected = $derived(settings.voice === v.id)}
                  <button
                    type="button"
                    aria-pressed={selected}
                    onclick={() => pickVoice(v.id)}
                    class="{CHOICE} {selected ? CHOICE_ON : CHOICE_OFF}"
                  >
                    {v.label}
                  </button>
                {/each}
              </div>
            {/if}
          </fieldset>

          <!-- The fixed 9-column boards ignore the system font size, which
               would clip them, so they have a size control of their own. -->
          <fieldset>
            <legend class={LEGEND}>Cỡ chữ bảng</legend>
            <div class="grid grid-cols-4 gap-2">
              {#each BOARD_TEXT_SCALES as scale, i (scale)}
                {const selected = $derived(settings.boardTextScale === scale)}
                <button
                  type="button"
                  aria-pressed={selected}
                  onclick={() => pickBoardTextScale(scale)}
                  class="{CHOICE} {selected ? CHOICE_ON : CHOICE_OFF}"
                >
                  {BOARD_TEXT_SCALE_LABELS[i]}
                </button>
              {/each}
            </div>
          </fieldset>

          <fieldset>
            <legend class={LEGEND}>Giao diện</legend>
            <div class="grid grid-cols-3 gap-2">
              {#each THEMES as [v, label] (v)}
                {const selected = $derived(settings.theme === v)}
                <button
                  type="button"
                  aria-pressed={selected}
                  onclick={() => pickTheme(v)}
                  class="{CHOICE} {selected ? CHOICE_ON : CHOICE_OFF}"
                >
                  {label}
                </button>
              {/each}
            </div>
          </fieldset>

          <fieldset>
            <legend class={LEGEND}>Màu ô trống</legend>
            <p class="mb-2 text-sm text-slate-600 dark:text-slate-300">Mẫu sẵn</p>
            <div class="grid grid-cols-5 gap-2">
              {#each PRESETS as [hex, name] (hex)}
                {const selected = $derived(
                  settings.emptyCellColor.toLowerCase() === hex.toLowerCase(),
                )}
                <button
                  type="button"
                  aria-label="Đặt màu {name}"
                  aria-pressed={selected}
                  onclick={() => pickColor(hex)}
                  style:background-color={hex}
                  class="h-11 rounded-xl border border-slate-900/20 dark:border-white/30
                         {selected
                           ? 'ring-3 ring-rose-600 dark:ring-rose-400 ring-offset-2 ring-offset-white dark:ring-offset-slate-800'
                           : ''}"
                ></button>
              {/each}
            </div>
            <label class="mt-3 flex min-h-11 items-center gap-3">
              <span class="text-sm text-slate-600 dark:text-slate-300">Tuỳ chỉnh</span>
              <input
                type="color"
                aria-label="Chọn màu tuỳ ý"
                value={settings.emptyCellColor}
                oninput={onPickerInput}
                class="h-11 w-14 cursor-pointer rounded-xl border border-slate-300 dark:border-slate-600 bg-transparent p-1"
              />
              <code class="font-mono text-sm uppercase text-slate-600 dark:text-slate-300">
                {settings.emptyCellColor}
              </code>
            </label>
          </fieldset>
        </div>

        <div
          class="flex flex-none gap-3 border-t border-slate-200 dark:border-slate-700 px-5 pt-3
                 pb-[calc(0.75rem+env(safe-area-inset-bottom))] sm:px-6 sm:pb-3"
        >
          <button
            type="button"
            onclick={() => (confirmingReset = true)}
            class="btn btn-outline"
          >
            Đặt lại
          </button>
          <button type="button" onclick={close} class="btn btn-rose flex-1">
            Xong
          </button>
        </div>
      </div>
    </div>

    {#if confirmingReset}
      <ConfirmDialog
        title="Đặt lại tất cả cài đặt về mặc định?"
        body="Chế độ sẽ trở về Người chơi."
        confirmLabel="Đặt lại"
        onconfirm={confirmReset}
        oncancel={() => (confirmingReset = false)}
      />
    {/if}
  {/if}
</div>

<style>
  /* Slides up as a sheet, pops in as a dialog. The keyframes are global. */
  .panel {
    animation: sheet-up 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  }
  @media (min-width: 40rem) {
    .panel {
      animation: pop-in 0.3s cubic-bezier(0.16, 1, 0.3, 1);
    }
  }
  @media (prefers-reduced-motion: reduce) {
    .panel {
      animation: none;
    }
  }
</style>
