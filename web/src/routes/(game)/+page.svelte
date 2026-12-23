<script>
  import { prefersReducedMotion } from "svelte/motion";
  import { slide } from "svelte/transition";
  import Bunting from "#lib/Bunting.svelte";
  import MasterPanel from "#lib/MasterPanel.svelte";
  import { masterState } from "#lib/master-store.svelte.js";
  import PageFooter from "#lib/PageFooter.svelte";
  import PlayerBoard from "#lib/PlayerBoard.svelte";
  import SettingsButton from "#lib/SettingsButton.svelte";
  import { settings } from "#lib/settings-store.svelte.js";

  // The caller bar is docked over the page bottom while a round is live.
  const hasCallerBar = $derived(
    settings.mode !== "player" && masterState.remaining.length > 0,
  );
</script>

<svelte:head>
  <!-- Same as in app.html, for coming back from another page. -->
  <title>Lô tô — Hội chợ TN1</title>
</svelte:head>

<div class="bunting">
  <Bunting />
</div>

<div
  class="flex flex-1 flex-col items-center px-2 pt-2 sm:px-3 wide:pt-1
         {hasCallerBar ? 'pb-28 wide:pb-8' : 'pb-4 sm:pb-12'}"
>
  <div
    class="w-full max-w-2xl
           {settings.mode === 'player' ? 'wide:max-w-5xl' : 'wide:max-w-7xl'}"
  >
    <header class="relative mb-4 text-center">
      <div class="absolute top-0 right-0">
        <SettingsButton />
      </div>
      <h1
        class="title font-extrabold italic tracking-tight text-rose-600 dark:text-rose-400"
      >
        Lô tô
      </h1>
      <p class="mt-1 text-sm text-slate-600 dark:text-slate-300">
        🏮 Hội chợ TN1
      </p>
    </header>

    <div
      class={settings.mode === "both"
        ? "wide:grid wide:grid-cols-2 wide:items-start wide:gap-6 lg:gap-12"
        : ""}
    >
      {#if settings.mode !== "master"}
        <div class="min-w-0">
          <PlayerBoard />
        </div>
      {/if}

      {#if settings.mode !== "player"}
        <div
          class={settings.mode === "both" ? "mt-10 min-w-0 wide:mt-0" : ""}
          transition:slide={{ duration: prefersReducedMotion.current ? 0 : 250 }}
        >
          <MasterPanel />
        </div>
      {/if}
    </div>

    <PageFooter />
  </div>
</div>

<style>
  /* Edge to edge, across the side insets that `body` pads for. */
  .bunting {
    margin-inline: calc(-1 * env(safe-area-inset-left))
      calc(-1 * env(safe-area-inset-right));
  }
  .title {
    font-size: 3rem;
    line-height: 1;
  }
  @media (min-width: 40rem) and (min-height: 31.26rem) {
    .title {
      font-size: 4.5rem;
    }
  }
</style>
