# Codebase Summary

Paths are relative to `web/`. How the parts work together is in
[system-architecture.md](system-architecture.md).

## Routes

| File | Purpose |
|---|---|
| `src/app.html` | HTML shell: metadata, pre-paint theme script, static splash |
| `src/routes/+layout.js` | `ssr = false`, `prerender = true` |
| `src/routes/+layout.svelte` | Styles, registers the service worker, update banner |
| `src/routes/(game)/+layout.svelte` | Loads the stores, "running in another tab" screen |
| `src/routes/(game)/+page.svelte` | The game: bunting, header, the panels for `settings.mode`, footer |
| `src/routes/privacy/` | Privacy policy, rendered into the HTML (`ssr = true`) |
| `src/hooks.server.js` | Takes the game's head and splash out of the privacy page |

## Components (`src/lib/`)

| File | Purpose |
|---|---|
| `PlayerBoard.svelte` | The 9×9 card in three 3×9 sections, marking, "Chờ" toast, following the host in "Cả hai" mode |
| `PlayerEmptyState.svelte` | Before a card exists: two tilted sample cards, shortcuts to host mode and "Cả hai" |
| `KinhDialog.svelte` | Win dialog with the row's five numbers |
| `MasterPanel.svelte` | Host panel: round control, auto-call, layout of the parts below |
| `CallerBar.svelte` | The draw / start / stop button, docked to the bottom or sticky in its column |
| `CallerHero.svelte` | Latest number, counts, end-of-round message |
| `CallerBoard.svelte` | 11×9 tracking board with draw order |
| `CallerHistory.svelte` | All numbers in draw order, collapsed |
| `AutoCountdown.svelte` | Ring that shows the time to the next draw |
| `MasterEmptyState.svelte` | Before a round exists: a pile of tokens, shortcut to player mode |
| `SettingsButton.svelte` | Gear button and settings sheet / dialog |
| `ConfirmDialog.svelte` | In-app replacement for `confirm()` |
| `Bunting.svelte` | Decorative pennants |
| `PageFooter.svelte` | Tagline, credit, privacy link |

## Modules (`src/lib/`)

| File | Purpose |
|---|---|
| `game-logic.js` | Card generation, row checks, card persistence |
| `row-events.js` | Which rows to announce after the marks change (pure) |
| `player-auto-cross.js` | Applies the host's numbers to a card; checks the card's round; finds calls taken back (pure) |
| `confetti.js` | Position and timing of each confetti piece (pure) |
| `master-store.svelte.js` | The host's deck and round id |
| `settings-store.svelte.js` | Settings, their validation, and applying them to the document |
| `caller-signals.svelte.js` | Pause / stop signals for auto-call |
| `voice.js` | Playback: number, then at most one event |
| `voice-cache.js` | Offline copy of a voice other than the default |
| `audio-manifest.js` | Voice list, clip names, clip URLs |
| `active-tab.svelte.js` | One active tab at a time (`BroadcastChannel`) |
| `update-prompt.svelte.js` | State of the update banner |
| `overlay-history.js` | Back gesture closes the topmost overlay |
| `focus-trap.js` | Focus and scroll lock for dialogs |
| `wake-lock.js` | Keeps the screen on during a round |

Tests sit beside their module as `*.test.js`.

## Styles and assets

| Path | Purpose |
|---|---|
| `src/app.css` | Tailwind import, colour tokens, `dark` and `wide` variants, shared classes, animations |
| `src/fonts.css` | Be Vietnam Pro faces |
| `static/audio/{voiceId}/*.mp3` | 92 clips per voice: 1–90, `cho`, `kinh` |
| `static/audio/manifest.json` | Voice list |
| `static/icons/` | PNG icons and their SVG sources |
| `static/manifest.webmanifest` | Web app manifest |

## Build and configuration

| Path | Purpose |
|---|---|
| `vite.config.js` | Tailwind, SvelteKit options, service worker generation, dev server |
| `base-path.js` | Base path per build profile |
| `scripts/verify-pwa-build.mjs` | Post-build checks (`npm run verify:pwa`) |
| `scripts/generate-audio.py` | Regenerates the voice clips |
| `eslint.config.mjs`, `jsconfig.json` | Lint; type checking of the JSDoc types |
| `../.github/workflows/ci.yml` | Lint, type check, tests, both builds, deploys |

## Storage keys

`loto_settings`, `loto_master`, `loto_grid`, `loto_crossed`,
`loto_manualUnticks`, `loto_cardRound`. A stored `masterMode: true` is read as
`mode: "both"`.
