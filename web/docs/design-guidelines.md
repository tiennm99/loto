# Design Guidelines

A Vietnamese fair stall, drawn flat: solid colours, one printed card, wooden
number discs, a string of pennants. No gradients anywhere. The styles live in
`src/app.css` (tokens, `.token`, `.card-frame`, `.btn*`, animations) and
`src/fonts.css`; components add only what is their own.

## Colour

Colour says who acts: **rose = player, amber = host, sky = draw / called**.

| Role | Light | Dark | Used for |
|---|---|---|---|
| Player | `#E11D48` | `#E11D48` fill, `#FB7185` text | Title, "Tạo bảng mới", "Xong", "Dừng", selected settings, focus ring |
| Host | `#B45309` | `#B45309` fill, `#FBBF24` text | "Quản trò" heading, "Ván mới", "Kinh!" |
| Draw | `#0369A1` | `#0369A1` | "Xổ số", "Bắt đầu" |
| Token fill (`--token-bg`) | `#FDE68A` | `#FEF3C7` | Every called number |
| Token ring (`--token-ring`) | `#0284C7` | `#38BDF8` | Every called number |
| Token digits (`--token-text`) | `#0369A1` | `#0369A1` | Every called number |
| Card frame (`--section-accent`) | `#1565C0` | `#64B5F6` | Player card frame and section labels |
| Page (`--background`) | `#FFFBEB` cream | `#050813` navy | Page, caller bar |
| Completed row | sky-200, sky-700 text | sky-900/60, sky-200 text | Player card |
| Crossed cell | red-50, red-700 text | red-950/40, red-300 text | Player card |
| "Chờ" toast | `#FBBF24`, `#451A03` text | same | Toast |
| Awaited cell | `#FEF3C7`, `#B45309` ring | `#4D3A17`, `#FBBF24` ring | Player card |

- The token fill must differ clearly from the page, or a called number reads
  as an empty ring.
- White text needs amber-700 or darker behind it; amber-600 is only 3.2:1.
- `--empty-cell-bg` is the user's choice (Excel "Standard Purple" `#7030A0` by
  default). It fills the blank cells of both boards.
- The browser and status bar (`theme-color`) follow the app's theme, not the
  system's: `#1565C0` in light, `#050813` in dark. The pre-paint script in
  `app.html` sets it first, `applyTheme()` keeps it in step.
- Text and button pairs meet WCAG AA (4.5:1).

## Type

- **Be Vietnam Pro** (`--font-sans`), drawn for Vietnamese diacritics and
  self-hosted in three cuts: 400, 700, and 800 italic for the title. The
  medium and semibold utilities resolve to one of these, so use `font-bold`.
- **Roboto Condensed 700** through `.tan-tan-num`: tall, tight digits like the
  printed Tân Tân card. Every game number uses it: card, host board, tokens,
  toast, countdown. Settings values and prose do not.
- Title: 48px, 72px from `sm` up, except on a phone held sideways.
- Body 16px; secondary text 14px, never lighter than slate-600 in light or
  slate-300 in dark when it carries information.
- Board digits scale with "Cỡ chữ bảng" (`--board-text-scale`: 0.9, 1, 1.15,
  1.3) and are capped to the cell, so two digits always fit at 320px.

## Components

### Buttons

Pills, flat, at least 48px high, `scale: 0.95` while pressed.

| Class | Use |
|---|---|
| `.btn-rose` | Main player action, "Dừng", closing a dialog |
| `.btn-amber` | "Ván mới" when there is no live round |
| `.btn-outline-amber` | "Ván mới" during a round, so it cannot be mistaken for the draw button |
| `.btn-sky` | "Xổ số", "Bắt đầu" |
| `.btn-outline` | Secondary: "Xoá đánh dấu", cancel, "Đặt lại", mode shortcuts |

"Tạo bảng mới" and "Xoá đánh dấu" stay on one row down to 320px.

### Token (con lô tô)

`.token` is a solid disc with a painted ring. Set the size with `w-*`/`h-*`,
digits at about 0.6 of the diameter. It is used for the hero, recent draws,
the caller bar, called board cells, the host's empty state and the Kinh
dialog, so a called number looks the same everywhere.

### Player card

- `.card-frame`: a 4px bar in the section accent on all four sides, 8px radius.
- Three 3×9 sections, each under an italic uppercase label between two rules:
  *Lô tô*, *TN1 (2014-2017)*, *Độc-Đỉnh-Điên*.
- Cells are 3:4 at every size. From `md` up the card's width follows the window
  height (`max(400px, min(100%, (100dvh - 340px) * 0.75))`), so the whole card
  stays on screen.
- **Slash** (`.cell-crossed`): an SVG line from bottom left to top right,
  stretched to the cell, with a 3.5px non-scaling stroke in `#EF4444`. It stops
  5px short of the cell edges so neighbouring marks do not merge. In a
  completed row it turns `#0284C7` (`.cell-crossed-win`). It is wiped in over
  200ms.
- A row one number away pulses its section label and rings the awaited cell.

### "Chờ N" toast

Fixed at the top, 8px below the safe area, over the title and clear of the
card. A solid amber pill, 24px bold text, the number at 32px. It lasts 5s and
taps pass through it. It is hidden from assistive technology; an always-mounted
`role="status"` element carries the same text.

### Host panel

- **Hero**: the latest number (112px token on phones, "–" before the first
  draw), with "Đã xổ 23/90" and "Còn lại 67". Its height never changes.
- **Recent draws**: one clipped row of 36px tokens, newest first. "Bỏ số vừa
  xổ" (outline) sits on their caption row, away from the draw button; the row
  keeps its height while the button is hidden, so the first draw moves nothing.
- **Board**: 11×9, aligned by last digit. An uncalled number is plain slate
  text; a called one is a token filling 82% of the cell (92% at the two larger
  text sizes) with its draw order in the top right corner; the latest has a
  red ring.
- **"Thứ tự đã xổ"**: closed by default and below the board, because it grows.
  Nothing above the board changes height, so the board never moves.
- **Caller bar**: the only place with "Xổ số" / "Bắt đầu" / "Dừng". Below the
  `wide` breakpoint it is fixed to the bottom edge on the page background with
  a 1px top border, and repeats the latest number and the count beside the
  button. At `wide` it is sticky at the top of the caller column and shows
  only the button. The update banner sits above it, never over it.
- **Countdown ring**: 44px, in the caller bar while auto-call runs.

### Dialogs

- **Settings**: a bottom sheet below `sm` (rounded top, at most 88dvh, slides
  up), a centred dialog from `sm` up. Left-aligned; only the middle scrolls, so
  the title, "Đặt lại" and "Xong" stay visible. Order: Chế độ hiển thị, Tự động
  xổ, Âm thanh, Cỡ chữ bảng, Giao diện, Màu ô trống. A hint line must add
  something its heading does not say.
- **Kinh**: "Kinh!" at 56px, the row, its five numbers as tokens for the host
  to check, and in "Cả hai" mode whether all five were called. A further Kinh,
  or one while another row is one number away, adds emoji confetti. The pieces
  spread over the width; each has its own delay, drift and speed, computed from
  its index (`confetti.js`).
- **Confirm** (`ConfirmDialog.svelte`): buttons name the action, the safe
  choice has focus. Ask only when something would be lost.

### Empty states

A real-looking card section, tilted, over a blank second card; and a loose
pile of five tokens for the host. Full strength, never faded: they invite, a
faded widget looks disabled. Each offers a way to the other role when it is
the only panel on screen; the player's also offers "Cả hai".

### Privacy page

`/privacy`: plain text in the `max-w-2xl` column, Vietnamese first, then
English. No bunting, no panels. The footer links to it.

### Bunting

`Bunting.svelte`: a static string of rose, amber, sky and white pennants across
the top of the page, 20px high (36px from `sm`). The one piece of decoration.

## Layout

- Mobile first, `max-w-2xl` column. The card fits a 390×844 phone without
  scrolling in player mode.
- `wide:` is one variant for two cases: 1024px and up, or a phone held
  sideways.
  - **Quản trò**: two columns, 5:7. Controls, hero and recent draws stick on
    the left; the board on the right is sized to the window height.
  - **Cả hai**: card on the left, host panel on the right.
- In "Quản trò" mode a draw scrolls to the hero, and only when the hero is off
  screen. In "Cả hai" a draw never scrolls the page.
- `env(safe-area-inset-*)` is applied on `body`, and again on anything `fixed`.

## Motion

| Name | Time | Use |
|---|---|---|
| `fade-in` | 0.2s | Dialog backdrops, update banner |
| `sheet-up` | 0.3s | Settings on phones |
| `pop-in` | 0.3–0.4s | Dialogs |
| `token-drop` | 0.35s | A new number landing in the hero |
| `cross-draw` | 0.2s | Slash |
| `toast` | 5s | "Chờ N" |
| `section-pulse`, `cell-waiting-pulse` | 2.4s, 1.6s | Awaited number |
| `bounce-slow`, `spin-slow` | 1.5s, 3s | Kinh dialog emoji |
| `confetti-fall` | 1.5–2.6s, up to 0.9s delay | Kinh confetti |

`prefers-reduced-motion: reduce` turns all of it off. State must stay readable
without motion.

## Copy and emoji

- Vietnamese, short, directive: "Nhấn … để …", "Chờ 82", "Kinh!".
- Emoji are decoration: 🏮 (subtitle), 🎉 ✨ 🎊 🎶 🥳 (Kinh), 🎫 🎤 (empty
  states), 🥢 🎋 (confetti), ❤️ (footer). Controls use inline SVG.

## Accessibility

- Touch targets are at least 44px; board cells are as large as the grid allows.
- One focus ring for the whole app, on `:focus-visible` only: a tapped cell
  must not keep a ring that looks like a game state.
- Colour presets are read by name ("Đặt màu Đỏ đậm"), not by hex code.
- Cells expose `aria-pressed` and "Số 5, đã đánh dấu"; host board cells read
  "32, đã xổ thứ 1".
- Dialogs trap focus and close with Escape, the backdrop or the back gesture.
  Escape closes only the topmost one.
