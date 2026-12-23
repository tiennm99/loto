# Lô Tô — Project Overview & PDR

## What is Lô Tô?

This app replicates **Lô tô hội chợ** (Vietnamese fairground / carnival lô tô),
specifically the **Tân Tân** style most familiar from southern Vietnam class
reunions and Tết gatherings. Inspiration: TN1 class reunions (2014–2017)
where players ran build of physical bingo cards.

It is **not** the British Bingo 90 / Italian Tombola 3×9 / 15-number ticket.
That format is intentionally out of scope.

## Game Variant & Scope

### In scope (Lô tô hội chợ Tân Tân)
- **Card**: 9 rows × 9 columns. Exactly **5 numbers per row** AND exactly
  **5 numbers per column** (45 numbers per card; 36 blanks).
- **Visual layout**: card displayed as 3 stacked 3×9 mini-cards with
  separator labels — *Lô tô*, *TN1 (2014-2017)*, *Độc-Đỉnh-Điên* — in the
  layout of the physical Tân Tân BAMBOORAFT paper sheet (tall 3:4 cells,
  condensed bold black numbers on white, purple empty-cell background by
  default — Excel Standard Purple `#7030A0`).
- **Column ranges**: col 0 = 1–9, col 1 = 10–19, …, col 7 = 70–79,
  col 8 = 80–90.
- **Within a column**: numbers placed top-to-bottom in **ascending** order.
- **Visual rhythm (soft)**: the generator avoids rows with 3 consecutive
  filled columns whenever possible (rejection-sampled per card). Hard
  invariants (5 per row + 5 per col) always win if the constraint can't
  be satisfied.
- **Number pool**: 1–90.
- **Win condition**: 1 row complete = **"Kinh!"**. After winning, the player
  may keep playing further rows (game does not end).
- **Waiting state**: when a row needs only 1 number, app announces **"Chờ N"**.
- **Host (quản trò)** draws numbers from a shuffled 1–90 deck, tracks them on
  a master board (called numbers become amber tokens with a blue ring, the most
  recent one has a red ring, the rest stay plain), and may also play their own
  card.
- **Settings**: a gear button in the header opens a sheet (a dialog on larger
  screens) with, in this order:
  - Chế độ hiển thị: Người chơi / Quản trò / Cả hai
  - Tự động xổ: auto-call and its speed, 1–10 seconds (not in player mode)
  - Âm thanh: voice switches for host and player, and the voice
  - Cỡ chữ bảng: board number size, four steps
  - Giao diện: auto / light / dark; auto follows the OS
  - Màu ô trống: 10 Excel preset swatches or a custom colour

  "Đặt lại" asks before it restores the defaults. Persisted to `loto_settings`.

### Out of scope
- 3×9 / 15-number Bingo 90 / Tombola tickets (European format).
- Two-line and full-house win tiers.
- Custom number ranges (1–75 American bingo, etc.).
- Stake / pot / payout logic.
- Multiplayer real-time sync.

## Core Mechanics

- **Players**: Generate a randomized 9×9 card. The generator guarantees 5 per
  row and 5 per column (constraint-aware picker, not loose weighted random).
  Numbers within each column ascend top-to-bottom. Click cells to mark them.
- **Host**: Draws numbers randomly from a shuffled 1–90 deck, by hand or on a
  timer, shows the current number, and tracks all called numbers on an **11×9 master board
  aligned by ones-digit** (col 0 = 1–9, col 8 = 80–90; 1 / 11 / 21 / … / 81
  share row 1, etc.). Each called cell shows its 1-based **draw order** as a
  small number in its corner so the host can quickly verify a "Kinh!" claim by reading
  the order across the winning row.
- **Bingo**: When a row is complete, a popup shows "Kinh!" and the row's five
  numbers to read out to the host. In "Cả hai" mode it also says whether all
  five were called, and auto-call stops. The player keeps playing afterward —
  no game-end gate. Undoing a mark makes the row eligible again.
- **Waiting**: "Chờ N" toast when a row is one number away.
- **Rounds**: In "Cả hai" mode the card follows the host's round: a new round
  clears its marks, also when it was started while the card was hidden.
- **Undo**: "Bỏ số vừa xổ" takes back the last number after a confirmation, also
  after the 90th. It can come out again later, and auto-call stops.
- **End of round**: After the 90th number the host sees "Hết số! Đã xổ đủ 90
  số" and "Ván mới" becomes the main button.
- **Confirmations**: asked only when something would be lost: marks on the
  card, numbers already drawn, the last number, all settings.

## Tech Stack

- **Framework**: SvelteKit 3 with Svelte 5 (runes mode)
- **Runtime**: Svelte 5 runes ($state, $derived, $effect, $props)
- **Styling**: Tailwind CSS 4 (utility-first, animations)
- **Persistence**: localStorage (no backend)
- **Audio**: pre-generated MP3 clips bundled under `static/audio/{voiceId}/`. Built once by `scripts/generate-audio.py` using free `edge-tts` (Microsoft Neural). Runtime plays via plain HTML5 Audio — no TTS API at runtime.
- **Deploy**: GitHub Pages at `/loto` (canonical, via GitHub Actions)
- **Dev Profile**: code-server compatible via `/absproxy/{port}` basePath + HMR proxy config

## Architecture Overview

One game page and a privacy page. `settings.mode` decides whether the game shows the player card, the host
panel, or both. State is entirely client-side. See
[system-architecture.md](system-architecture.md).

## Deployment

- **Production**: GitHub Pages at `https://tiennm99.github.io/loto/` (canonical, basePath `/loto`). Deployed by the `deploy-pages` job in `.github/workflows/ci.yml` on push to `main`.
- **Development**: `npm run dev` (local), `npm run dev:codeserver` (code-server via proxy).
- **Build**: `npm run build:gh` generates static export to `build/` directory with the `/loto` basePath.

## Key Acceptance Criteria

### Player card

- [x] Player card is 9×9 with **exactly 5 per row and 5 per column**.
- [x] Numbers within each column are **ascending top-to-bottom**.
- [x] No row has 3 consecutive filled columns (soft constraint, rejection-sampled).
- [x] Player card rendered as 3 stacked mini-cards with separator labels in a closed frame.
- [x] The whole card fits a 390×844 phone in player mode without scrolling.
- [x] Player numbers comfortably readable on a 360 px viewport; no overflow at 320 px.
- [x] Player can click cells to toggle crossed state.
- [x] Player can clear all marks without regenerating the card (confirm prompt when marks exist).
- [x] Cell tap on mobile gives haptic + active-press + animated cross-out feedback.
- [x] "Chờ N" toast when a row is one number away; it never covers the card or blocks a tap.
- [x] Popup when a row is complete, with the row number, "Kinh!" and its five numbers.
- [x] A row that is undone and completed again raises "Kinh!" again.
- [x] A further Kinh, or one while another row waits, adds a CSS confetti rain.
- [x] Player may keep marking after a Kinh — no game-end lock.

### Host

- [x] Host can draw numbers and see them on the **11×9 last-digit-aligned master board**.
- [x] Master board shows **draw order** on each called cell for Kinh verification.
- [x] Draw button, latest number and board are usable together: the button stays on screen and the board does not move between draws.
- [x] "Số vừa xổ" hero is the focal point. In "Quản trò" mode a draw scrolls it into view when it is off screen; in "Cả hai" mode a draw never scrolls the page.
- [x] A double tap on "Xổ số" draws one number.
- [x] The last number can be taken back; it returns to a random place in the deck.
- [x] Auto-call timer (1–10s) with start/stop button; pauses while Settings or a confirmation is open, stops when the host's own card completes a row.
- [x] Side-by-side layout on laptops, TVs and phones held sideways.
- [x] The end of the round is announced.

### Voice

- [x] The called number is spoken in Vietnamese (bundled MP3, no runtime TTS API).
- [x] "Chờ" when a row is one away and "Kinh" on bingo, always after the number that caused it.
- [x] Voice picker in settings — every Vietnamese edge-tts voice.

### App

- [x] Settings sheet with 6 sections; applies to both boards; persisted; reset asks first.
- [x] Theme switcher (auto / light / dark); the browser bar follows it.
- [x] First screen shows a sample card and ways to the host mode and "Cả hai".
- [x] Privacy policy at `/privacy`, readable without JavaScript, Vietnamese and English.
- [x] Offline after the first load, with the chosen voice.
- [x] Card, marks, round and settings survive a reload.
- [x] HMR works on code-server via proxy.

## Visual Language

Flat fair-stall look: solid colours, rose for the player, amber for the host,
sky for draws, a printed card frame, wooden number tokens, a string of
pennants. See [design-guidelines.md](design-guidelines.md).

Ideas for later are in [development-roadmap.md](development-roadmap.md).
