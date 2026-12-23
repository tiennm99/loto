<script>
  import { onMount } from "svelte";
  import {
    activeTab,
    claimActiveTab,
    watchActiveTab,
  } from "#lib/active-tab.svelte.js";
  import { loadMaster } from "#lib/master-store.svelte.js";
  import { loadSettings, settings } from "#lib/settings-store.svelte.js";
  import { cacheVoice } from "#lib/voice-cache.js";

  let { children } = $props();

  // Hydrate the global stores before anything renders (the game is
  // client-only, so storage is available here): the first frame already has
  // the saved mode, and PlayerBoard reads the full `masterState.called`.
  loadSettings();
  loadMaster();

  // Only the game claims the active tab: a tab that shows another page must
  // not freeze a round. The cleanup is returned so HMR / route changes close
  // the BroadcastChannel cleanly.
  onMount(() => watchActiveTab());

  // On start and whenever another voice becomes the active one.
  $effect(() => {
    void cacheVoice(settings.voice);
  });

  // Reclaiming a frozen tab: while this tab was frozen, the peer tab may
  // have drawn more numbers and persisted them. Re-read localStorage BEFORE
  // flipping `inactive` back off, so the children remount with the peer's
  // authoritative state instead of this tab's stale in-memory snapshot —
  // otherwise MasterPanel's save effect would immediately roll the round
  // back to whatever this tab last held.
  function reclaimTab() {
    loadSettings();
    loadMaster();
    claimActiveTab();
  }
</script>

{#if activeTab.inactive}
  <button
    type="button"
    onclick={reclaimTab}
    class="fixed inset-0 z-50 flex flex-col items-center justify-center
           bg-slate-900/95 text-white text-center px-6
           cursor-pointer focus:outline-none"
    aria-label="Phiên Lô tô đang chạy ở tab khác. Nhấn để tiếp tục tại đây."
  >
    <p class="text-2xl sm:text-3xl font-bold mb-3">
      Phiên Lô tô đang chạy ở tab khác
    </p>
    <p class="text-base text-slate-300 max-w-sm">
      Nhấn để tiếp tục tại đây. Tab kia sẽ tự động dừng.
    </p>
  </button>
{:else}
  {@render children()}
{/if}
