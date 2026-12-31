# Next-session TODO

Open work for `web/` (SvelteKit PWA, deployed to GitHub Pages at the
`/loto/` base) and `android/` (native Kotlin + Jetpack Compose app).

## Highest leverage (start here)

### Android checks on a real device

An emulator cannot settle these.

- [ ] Launcher drawer shows `Lô tô` with the brand icon; themed-icon mode
      tints it.
- [ ] Audio by ear: a drawn number plays in Vietnamese; both voices switch
      (`hoai-my` ↔ `nam-minh`); rapid draws cut each other off; Chờ + number
      has no awkward pause when the setting is on.
- [ ] Audio focus: playback layers over background music without pausing
      it (decided: no focus request — see `ExoVoicePlayer`); incoming
      call behaves normally.
- [ ] "Cỡ chữ bảng" survives closing and reopening the app.
- [ ] TalkBack: mark a card, draw and take back a number, read the Kinh
      dialog.
- [ ] Sideload onto real devices (API 24, 31, 36) and BlueStacks. On API
      24–30 also check the launch splash.

### Google Play production release

Google answered the application of 2026-12-23 with "requires more testing" on
2026-12-25, as it did the one before on 2026-10-13. It asks for at least 12
testers opted in to the closed test for 14 more days from that review. On
2026-12-31 Play Console counted 12 testers, opted in for 6 days in a row, so
the earliest next application is around 2027-01-08. The store listing is
published, and 0.3.1 (the same app as 0.3.0) was sent to the closed track.

- [ ] Recruit a few spare testers: 12 is the minimum, so one leaving breaks
      the 14 days.
- [ ] Ask the testers to play with sound on, and write down their feedback
      with dates. The application asks for it.
- [ ] Apply again when Play Console → Dashboard shows the 14 days as met.
- [ ] When access is granted: finish the device checks above, then promote
      the tested release to production by hand and choose the countries. The
      first production release cannot be staged. Paste the notes from
      `store/listing/<locale>/release-notes.txt`.
- [ ] Listen to `store/video/promo.mp4` (not in git; `store/README.md` has
      the build steps), upload it to YouTube as unlisted with ads off, and
      add the link to the listing.
- [ ] After release: install from Play on a real device, play a round in
      airplane mode, and watch Android vitals and reviews for a week.

`android-release.yml` uploads tagged releases to `tracks: alpha`, the closed
track. See `docs/play-store-publishing.md` → "Closed testing → production
access".

### PWA install verification (manual, post-deploy)

The service worker is confirmed on Pages: it installs, activates and
controls `/loto/`. What is left needs a physical Android Chrome and an
iOS Safari; no code.

**Lighthouse — GitHub Pages (`/loto/` base)**
- Open `https://tiennm99.github.io/loto/` in incognito Chrome.
- DevTools → Lighthouse → Perf + Best Practices + a11y.
- Confirm manifest `/loto/manifest.webmanifest` and icons
  `/loto/icons/...` resolve.

**Android Chrome (physical or emulator)**
- "Add to Home Screen" → install → launch.
- Splash is cream (`#fffbeb`). Status bar is `#1565c0` in light and
  `#050813` in dark, and follows Giao diện in settings.
- Standalone display (no Chrome chrome).
- Airplane mode → reload from home → app shell + default voice work.
- Pick Nam Minh, wait a few seconds, airplane mode → every number plays.
- After the next deploy the update banner appears above the caller bar.
- Maskable icon: long-press app icon, ensure mask doesn't crop the
  centered glyph. Verify in DevTools "Show maskable preview" too.
  The maskable art (`source-maskable.svg`) is now full-bleed with the
  glyph inside the 80% safe zone, matching the Android adaptive icon.

**iOS Safari**
- Share → Add to Home Screen.
- Icon uses `apple-touch-icon` (`/icons/icon-192.png`) — round-ish
  glyph, no white bars.
- Launch standalone, fonts legible under translucent status bar.
- Airplane mode → app shell + default voice play, and so does Nam Minh
  after it was picked online.

**Common gotchas**
- Manifest paths break under `/loto/` base → check `vite.config.js`
  PWA `manifest: false` + `app.html` uses `%sveltekit.assets%`.
- iOS install shows wrong icon → ensure `icons/icon-192.png` is
  192×192 actual size.

## Parked (Android)

- Share sheet for the called-numbers card (native `Intent.ACTION_SEND`).
- Background audio (play numbers while the screen is off) — needs a
  foreground service.
- iOS target — would now mean a separate SwiftUI app or reviving a
  cross-platform layer; substantially bigger than in the wrapper era.

## Decisions record (Android)

- **Fresh native Kotlin/Compose rewrite** (2026-08-31) replaced the
  Capacitor wrapper, reversing the 2026-05-10 retirement decision (user
  decision; trade-off accepted: web features now need manual Kotlin
  ports). Fresh code — nothing resurrected from the old port. Wrapper
  history preserved in git, like the old port before it.
- **No INTERNET permission** — makes "fully offline" a hard guarantee.
  The native app strips Media3's merged `ACCESS_NETWORK_STATE` too.
  Would have to come back if any remote feature is introduced.
- **No audio focus** (2026-08-31): voice clips are ~1s speech cues; the
  player never claims focus so background music keeps playing, but pauses
  on becoming-noisy (headphones unplugged). See `ExoVoicePlayer`.
- Historical: **Capacitor 8 wrapper, not TWA** (2026-08) — chosen for the
  first-launch offline guarantee. **Native Kotlin/Compose port retired**
  (2026-05-10) in favour of the wrapper, for maintenance parity; that
  port lives at commits `fe52232` / `9a35686`.

## Tech debt

- **M6 recomposition perf** — needs a profiled baseline on a device first.
  Reviewed 2026-10-12: Kotlin 2.2 enables strong skipping, but the 99
  `MasterBoard` cells are inlined in `for` loops inside one composable,
  so every draw re-runs all of them. If profiling shows jank, the cheap
  fix is a `MasterCell(num, order, isLast)` composable so only the two
  changed cells recompose per draw.
- **Voice list growth.** Each voice is about 1 MB. The default one is
  precached, any other is downloaded when picked and kept. With many
  voices (> 4), raise `maxEntries` (400 clips) in `vite.config.js` or
  drop voices no longer in use.

## New features (parking lot)

- Multiple cards per player.
- Spacebar to draw next number (master power-user shortcut).
- Internationalization (English UI). Vi default; en strings in a flat
  map. Maybe pick `paraglide-js` or roll our own minimal map.

## Open questions (carried from the Android pass)

- `boardTextScale` rungs are 0.9 / 1 / 1.15 / 1.3. Enough range for
  users who already run system font at 200%? It is the only size control
  for board digits, which do not follow the system font.
- The exit confirm fires at root regardless of round state. Worth
  gating on "is a round live" so an idle app just exits?
- The screen stays on for any unfinished host round, also after "Dừng" and
  before the first draw. Keep that, or let it sleep some minutes after the
  last draw? A change applies to `web/` too.
