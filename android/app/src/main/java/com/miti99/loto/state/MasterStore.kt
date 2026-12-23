package com.miti99.loto.state

import com.miti99.loto.game.DrawDeck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Shared reactive state for the master draw deck — the native counterpart of
 * `web/src/lib/master-store.svelte.js`. Application-scoped so the player side
 * reads the full `called` history directly (no single-slot bus that loses
 * history). Persists through [GameStateRepository] on every mutation.
 */
class MasterStore(
    private val repository: GameStateRepository,
    private val scope: CoroutineScope,
    private val deck: DrawDeck = DrawDeck(),
    /** Wall clock that round ids are taken from. */
    private val now: () -> Long = System::currentTimeMillis,
) {

    private val _state = MutableStateFlow(MasterRoundState(emptyList(), emptyList()))
    val state: StateFlow<MasterRoundState> = _state

    private val _loading = MutableStateFlow(true)
    /** True until [restore] has resolved once at startup; drives button gating. */
    val loading: StateFlow<Boolean> = _loading

    private val _autoCallStopRequests =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /**
     * Emits when the player side wants the running auto-call to stop (a row
     * completed in both mode). Requests are not replayed: one made while
     * nobody listens is dropped rather than stopping a later run.
     */
    val autoCallStopRequests: SharedFlow<Unit> = _autoCallStopRequests

    fun requestAutoCallStop() {
        _autoCallStopRequests.tryEmit(Unit)
    }

    // Set by every mutation so a still-in-flight restore() never
    // clobbers a round the user already started while the DataStore read was
    // pending (H1: restore races "Ván mới" the same way it races the
    // player's "Tạo bảng mới").
    private var mutatedBeforeRestore = false

    /** Restore the persisted round, if any. Call once on startup. */
    suspend fun restore() {
        val saved = repository.loadMasterState()
        if (saved != null && !mutatedBeforeRestore) {
            deck.restore(saved.called, saved.remaining)
            _state.value = saved
        }
        _loading.value = false
    }

    /**
     * Start a fresh round: empty called, full shuffled remaining, and a round
     * id that always differs from the previous one, even when the clock was
     * set back or two rounds start within the same millisecond.
     */
    fun startNewGame() {
        mutatedBeforeRestore = true
        deck.startNewGame()
        publishAndSave(roundId = maxOf(now(), _state.value.roundId + 1))
    }

    /**
     * Draw the next number from remaining into called.
     *
     * [onDrawn] runs before the new state is published. Collectors on
     * `Main.immediate` react inside the publish itself, so anything that has
     * to come before the player's reaction to this draw (reading the number
     * out before its "Chờ" / "Kinh") must happen there, not after this
     * returns.
     * @return the drawn number, or null if exhausted.
     */
    fun drawNext(onDrawn: (Int) -> Unit = {}): Int? {
        val next = deck.drawNext() ?: return null
        mutatedBeforeRestore = true
        onDrawn(next)
        publishAndSave(roundId = _state.value.roundId)
        return next
    }

    /**
     * Take back the last draw. The round id stays, which is how the player
     * side tells a shorter history from a new round.
     * @return the number taken back, or null if nothing is drawn.
     */
    fun undoLast(): Int? {
        val last = deck.undoLast() ?: return null
        mutatedBeforeRestore = true
        publishAndSave(roundId = _state.value.roundId)
        return last
    }

    private fun publishAndSave(roundId: Long) {
        val snapshot = MasterRoundState(deck.called, deck.remaining, roundId)
        _state.value = snapshot
        scope.launch { repository.saveMasterState(snapshot) }
    }
}
