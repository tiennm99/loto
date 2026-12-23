# System Architecture

A SvelteKit app without a backend: a client-only game with all state in
`localStorage`, and a static privacy page.

## Start-up

```
app.html          pre-paint script: dark class, theme-color, empty-cell colour
                  static "Lô tô" splash where the page title will be
+layout.svelte    onMount: remove splash, register the service worker
(game)/
+layout.svelte    script: loadSettings(), loadMaster()   (before first render)
                  onMount: watchActiveTab()
                  effect: cacheVoice(settings.voice)
+page.svelte      Bunting, header with SettingsButton,
                  PlayerBoard (unless mode = master),
                  MasterPanel (unless mode = player), PageFooter
```

`+layout.js` sets `ssr = false` and `prerender = true`, so storage is available
when the layout's script runs and the first frame already has the saved mode.

`/privacy` sits outside the `(game)` group and sets `ssr = true`, so its text is
in the HTML and needs no scripts, and opening it never freezes a round in
another tab. `src/hooks.server.js` takes the game's title, description and
splash from `app.html` out of that page while prerendering.

## State

| Store | Persisted as | Content |
|---|---|---|
| `settings-store.svelte.js` | `loto_settings` | Theme, mode, auto-call, voice, empty-cell colour, board text size |
| `master-store.svelte.js` | `loto_master` | `called`, `remaining` (together exactly 1–90), `roundId` |
| `PlayerBoard.svelte` | `loto_grid`, `loto_crossed`, `loto_manualUnticks`, `loto_cardRound` | The card, its marks, called numbers the player unticked, the round the marks belong to |
| `caller-signals.svelte.js` | — | `paused` and `stopRequests` for auto-call |
| `active-tab.svelte.js` | — | Whether another tab took over |
| `update-prompt.svelte.js` | — | Update banner |

Every load is size-capped and validated; bad data falls back to defaults.
Settings are validated key by key, a round only as a whole.

`roundId` is the time the round started, 0 when unknown. The card is not
mounted in "Quản trò" mode and can miss a "Ván mới"; comparing `loto_cardRound`
with `roundId` reveals that, and the marks are cleared before the replay. A card
made or cleared outside "Cả hai" stores 0, so a later switch to "Cả hai" adopts
the round and keeps the marks made by hand.

## A draw

```
MasterPanel.draw()
  ├─ drawNext()              called / remaining change, saved by an effect
  └─ playNumber(n)           if "Quản trò đọc số" is on
PlayerBoard effects ("Cả hai" mode)
  ├─ applyMasterCalls()      crosses every called number not handled yet
  └─ detectRowEvents()       rows newly completed, undone, or one away
       ├─ toast, Kinh dialog, status text
       ├─ stopAutoCall()     when a row completes
       └─ playBingo() or playWaiting()
```

The panels never import each other. The card reads `masterState.called`
directly and keeps an index of what it has handled, so it can replay the whole
round after a reload, a new card or a mode change.

"Bỏ số vừa xổ" calls `undoLastCall()`: the number goes back to a random place
in `remaining`, `roundId` stays, the playing clip is cancelled and auto-call is
turned off. In "Cả hai" the card sees that a call is gone from the same round
and unmarks it, without announcing anything; in "Quản trò", where no card is
mounted, `forgetStoredCall()` does the same on the saved card if it follows this
round.

Auto-call is an interval in `MasterPanel`. `callerSignals.paused` (set while
Settings is open) or an open confirmation suspends it and a full interval starts on resume;
`stopAutoCall()` ends it until the host presses "Bắt đầu" again.

## Voice

`voice.js` plays bundled MP3s through one shared `<audio>` element, unlocked by
the first tap because iOS allows later programmatic playback only on an element
that was played inside a gesture.

- A number replaces whatever is playing or queued.
- "Kinh" and "Chờ" wait until the number has been spoken (clip length minus
  0.75s of trailing silence). One event follows a number; "Kinh" beats "Chờ".
- With no number playing, an event plays at once.
- One token identifies the chain. Cancelling clears it, so a late callback from
  a replaced clip does nothing.
- At 1s per number the next draw can cut off a "Chờ". "Kinh" is always heard,
  because a completed row stops auto-call.

## Overlays

`focus-trap.js` keeps focus inside a dialog and locks page scroll.
`overlay-history.js` pushes one history entry per open overlay, so the back
gesture closes the topmost one. Settings renders into `document.body`, outside
the page header it is opened from. `ConfirmDialog` handles Escape in the
capture phase, so the dialog underneath stays open.

## Offline and updates

vite-plugin-pwa generates `sw.js` (`generateSW`, wired into the SvelteKit build
in `vite.config.js`; see the README for why). The manifest is the hand-written
`static/manifest.webmanifest`.

- **Precached on install**: the app shell, fonts, icons and the default voice's
  92 clips. `/privacy` is precached too; any other navigation is answered with
  the game.
- **Other voices**: `voice-cache.js` fetches all 92 clips, four at a time, when
  the voice is picked and again on start for whatever is missing. It waits for
  a controlling service worker, whose CacheFirst rule stores the clips in
  `loto-audio`. A plain fetch is needed because `<audio>` sends Range requests
  and their 206 answers cannot be stored; the rule answers those from the
  stored clip. Clips do not expire.
- **Updates**: a new version installs and waits. A banner offers "Tải lại"; the
  page never reloads by itself, which would end a live auto-call.

`npm run verify:pwa` checks the built service worker's wiring and base path,
that `index.html` has its placeholders filled and its stylesheet linked, and
that the privacy page is rendered, precached and served at `/privacy`.

## Base path

`base-path.js` resolves the base for each build: `""` by default, `/loto` for
GitHub Pages, `/absproxy/{port}` for code-server. Static files go through
`asset()` from `$app/paths`. Details are in
[deployment-guide.md](deployment-guide.md).
