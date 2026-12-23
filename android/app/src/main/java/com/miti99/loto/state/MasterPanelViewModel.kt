package com.miti99.loto.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miti99.loto.audio.VoicePlayerApi
import com.miti99.loto.audio.playNumber
import com.miti99.loto.settings.AppMode
import com.miti99.loto.settings.Settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * State and commands for the master (caller) panel, ported from
 * `web/src/lib/MasterPanel.svelte`. Deck data lives in the shared
 * [MasterStore]; this ViewModel adds the auto-call ticker, voice
 * announcements, and the countdown reset signal.
 *
 * No `onCleared()` cancel of [voicePlayer]: it is an app-scoped singleton
 * shared with [PlayerBoardViewModel], and `MainActivity.onDestroy()`
 * already releases it on the same final-exit (`isFinishing`) path. A
 * per-ViewModel cancel would be redundant, and would let one screen
 * tearing down cut audio the other is still using if the two ViewModels'
 * scopes ever diverged.
 */
class MasterPanelViewModel(
    private val masterStore: MasterStore,
    private val settings: StateFlow<Settings>,
    private val voicePlayer: VoicePlayerApi,
    /** Monotonic milliseconds, for spacing manual draws (see [drawManually]). */
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
) : ViewModel() {

    /** Master round data (called history + remaining deck). */
    val masterState: StateFlow<MasterRoundState> = masterStore.state

    /** True until the startup restore has resolved; gates "Ván mới" (H1). */
    val loading: StateFlow<Boolean> = masterStore.loading

    private val _autoRunning = MutableStateFlow(false)
    val autoRunning: StateFlow<Boolean> = _autoRunning

    // Whether the UI is visible. The web's ticker paused for free when the
    // page hid (throttled/paused WebView); a native ViewModel outlives
    // onStop, so the Activity drives this flag. Backgrounding pauses the
    // ticker without flipping autoRunning — it resumes on return.
    private val _foreground = MutableStateFlow(true)

    // The settings sheet covers the panel, so numbers drawn behind it would
    // be missed. Pauses the ticker the same way as [_foreground].
    private val _settingsOpen = MutableStateFlow(false)

    /** Bumped on each draw, manual or automatic (the web's `tickCount`). */
    private val _tickKey = MutableStateFlow(0)
    val tickKey: StateFlow<Int> = _tickKey

    /**
     * Bumped whenever the ticker starts waiting for a full interval: on
     * start, after each automatic draw, after a speed change and on return
     * from a pause. The countdown ring re-baselines on this, so it always
     * measures the interval that is really running.
     */
    private val _armKey = MutableStateFlow(0)
    val armKey: StateFlow<Int> = _armKey

    /** [clock] time of the last accepted manual draw of this round. */
    private var lastManualDrawAt: Long? = null

    init {
        // Auto-call ticker. collectLatest tears down and re-arms the loop
        // whenever autoRunning, a pause flag or the relevant settings change
        // — the native equivalent of the web's single $effect over
        // (autoRunning, autoCallEnabled, autoCallSpeed). Disabling the auto
        // setting mid-run also stops the run, and so does player mode: this
        // ViewModel outlives the hidden panel, whose "Dừng" button would be
        // the only way to stop it. Both are checked before the pauses because
        // the settings sheet, where they change, is itself a pause.
        viewModelScope.launch {
            combine(
                _autoRunning,
                _foreground,
                _settingsOpen,
                settings,
            ) { running, foreground, settingsOpen, s ->
                TickerInputs(
                    running = running,
                    paused = !foreground || settingsOpen,
                    hostVisible = s.mode != AppMode.PLAYER,
                    enabled = s.autoCallEnabled,
                    speed = s.autoCallSpeed,
                )
            }
                .distinctUntilChanged()
                .collectLatest { (running, paused, hostVisible, enabled, speed) ->
                    if (!running) return@collectLatest
                    if (!hostVisible) {
                        _autoRunning.value = false
                        voicePlayer.cancel()
                        return@collectLatest
                    }
                    if (!enabled) {
                        _autoRunning.value = false
                        return@collectLatest
                    }
                    if (paused) return@collectLatest
                    while (true) {
                        _armKey.value += 1
                        delay(speed * 1000L)
                        if (masterStore.state.value.remaining.isEmpty()) {
                            _autoRunning.value = false
                            break
                        }
                        drawNext()
                    }
                }
        }
        viewModelScope.launch {
            masterStore.autoCallStopRequests.collect { _autoRunning.value = false }
        }
    }

    /** Start a fresh round (the UI owns the confirmation dialog). */
    fun newGame() {
        voicePlayer.cancel()
        _autoRunning.value = false
        lastManualDrawAt = null
        masterStore.startNewGame()
    }

    /**
     * The "Xổ số" button. A second tap within [MANUAL_DRAW_GAP_MS] of the
     * previous one is ignored: it would replace a number nobody has seen or
     * heard yet. Auto-call never goes through here, so its interval is
     * unaffected.
     */
    fun drawManually() {
        val at = clock()
        val last = lastManualDrawAt
        if (last != null && at - last < MANUAL_DRAW_GAP_MS) return
        lastManualDrawAt = at
        drawNext()
    }

    /** Draw the next number and announce it when the master voice is on. */
    fun drawNext() {
        masterStore.drawNext { number ->
            if (settings.value.voiceEnabledMaster) voicePlayer.playNumber(number)
        } ?: return
        _tickKey.value += 1
        // L5: flip autoRunning off the instant the draw that empties the
        // deck lands, not on the *next* tick. Previously only the ticker
        // loop's own top-of-loop check caught this, one tick late — and
        // once the button hiding on remaining.isNotEmpty() kicks in,
        // toggleAuto() can no longer reach it either (it early-returns when
        // remaining is empty), so the stale `true` was unrecoverable until
        // that late tick. Also correct for a manual "Xổ số" draw (not from
        // the auto ticker) that happens to be the one that exhausts the
        // deck while auto-call was separately left on.
        if (masterStore.state.value.remaining.isEmpty()) {
            _autoRunning.value = false
        }
    }

    /**
     * Take back [number] if it is still the last draw (the UI owns the
     * confirmation dialog). Naming the number makes a repeated confirm
     * harmless. Auto-call stops, so the host decides when to go on.
     */
    fun undoLast(number: Int) {
        if (masterStore.state.value.called.lastOrNull() != number) return
        voicePlayer.cancel()
        _autoRunning.value = false
        lastManualDrawAt = null
        masterStore.undoLast()
    }

    /** Toggle the auto-call run; no-op when the deck is exhausted. */
    fun toggleAuto() {
        if (masterStore.state.value.remaining.isEmpty()) return
        _autoRunning.value = !_autoRunning.value
    }

    /** Driven by the Activity's onStart/onStop (see the ticker note above). */
    fun setForeground(foreground: Boolean) {
        _foreground.value = foreground
        if (!foreground) voicePlayer.cancel()
    }

    /**
     * Driven by whoever shows the settings sheet. Pauses auto-call while it
     * is open without flipping [autoRunning]; closing it starts a full fresh
     * interval. The number being read out is not cut off.
     */
    fun setSettingsOpen(open: Boolean) {
        _settingsOpen.value = open
    }

    companion object {
        const val MANUAL_DRAW_GAP_MS = 600L
    }
}

private data class TickerInputs(
    val running: Boolean,
    val paused: Boolean,
    val hostVisible: Boolean,
    val enabled: Boolean,
    val speed: Int,
)
