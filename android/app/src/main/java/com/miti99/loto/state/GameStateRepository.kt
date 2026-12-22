package com.miti99.loto.state

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.miti99.loto.game.CardGenerator
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Round id of a round saved without one, or of no round at all. */
const val UNKNOWN_ROUND_ID = 0L

/** The player's persisted round: card, marks, and explicit unticks. */
data class PlayerRoundState(
    val grid: List<List<Int>>,
    val crossed: List<List<Boolean>>,
    val manualUnticks: Set<Int>,
    /** [MasterRoundState.roundId] the card last followed in both mode. */
    val cardRound: Long = UNKNOWN_ROUND_ID,
)

/** The master's persisted round: draw history and the rest of the deck. */
data class MasterRoundState(
    val called: List<Int>,
    val remaining: List<Int>,
    /** Identifies one round from "Ván mới" to the next. */
    val roundId: Long = UNKNOWN_ROUND_ID,
)

/**
 * Round-state persistence so a process death or reboot restores the exact
 * game — the native counterpart of the web's `loto_*`/`loto_master`
 * localStorage keys. Matrices are stored as compact CSV/bitmask strings.
 * Both failure classes fall back instead of crashing (the web's
 * try/catch-everything localStorage posture): malformed payloads
 * shape-validate to "no saved round", and IO errors are swallowed on write
 * and read as empty state on load. A read that hangs past [readTimeout] also
 * reads as empty state, so `loading` gates can never stick forever.
 */
class GameStateRepository(
    private val dataStore: DataStore<Preferences>,
    private val readTimeout: Duration = 5.seconds,
) {

    private object Keys {
        val PLAYER_GRID = stringPreferencesKey("player_grid")
        val PLAYER_CROSSED = stringPreferencesKey("player_crossed")
        val PLAYER_MANUAL_UNTICKS = stringPreferencesKey("player_manual_unticks")
        val PLAYER_CARD_ROUND = longPreferencesKey("player_card_round")
        val MASTER_CALLED = stringPreferencesKey("master_called")
        val MASTER_REMAINING = stringPreferencesKey("master_remaining")
        val MASTER_ROUND_ID = longPreferencesKey("master_round_id")
    }

    private val cells = CardGenerator.NUM_ROWS * CardGenerator.NUM_COLS

    suspend fun loadPlayerState(): PlayerRoundState? {
        val prefs = readPrefs()
        val grid = parseGrid(prefs[Keys.PLAYER_GRID]) ?: return null
        val crossed = parseCrossed(prefs[Keys.PLAYER_CROSSED])
            ?: grid.map { row -> row.map { false } }
        val unticks = parseNumberList(prefs[Keys.PLAYER_MANUAL_UNTICKS])?.toSet() ?: emptySet()
        return PlayerRoundState(grid, crossed, unticks, parseRoundId(prefs[Keys.PLAYER_CARD_ROUND]))
    }

    suspend fun savePlayerState(state: PlayerRoundState) {
        write { prefs ->
            prefs[Keys.PLAYER_GRID] = state.grid.flatten().joinToString(",")
            prefs[Keys.PLAYER_CROSSED] =
                state.crossed.flatten().joinToString("") { if (it) "1" else "0" }
            prefs[Keys.PLAYER_MANUAL_UNTICKS] = state.manualUnticks.sorted().joinToString(",")
            prefs[Keys.PLAYER_CARD_ROUND] = state.cardRound
        }
    }

    suspend fun loadMasterState(): MasterRoundState? {
        val prefs = readPrefs()
        val called = parseNumberList(prefs[Keys.MASTER_CALLED]) ?: return null
        val remaining = parseNumberList(prefs[Keys.MASTER_REMAINING]) ?: return null
        // L3: called and remaining must exactly partition the 90-number
        // deck — disjoint and covering everything. Without this, a
        // partially-written/tampered file could restore an overlapping or
        // short deck, which PlayerAutoCross would then cross twice (or
        // never) on different cells.
        if (!isCompleteDeckPartition(called, remaining)) return null
        return MasterRoundState(called, remaining, parseRoundId(prefs[Keys.MASTER_ROUND_ID]))
    }

    suspend fun saveMasterState(state: MasterRoundState) {
        write { prefs ->
            prefs[Keys.MASTER_CALLED] = state.called.joinToString(",")
            prefs[Keys.MASTER_REMAINING] = state.remaining.joinToString(",")
            prefs[Keys.MASTER_ROUND_ID] = state.roundId
        }
    }

    private suspend fun readPrefs(): Preferences = try {
        withTimeoutOrNull(readTimeout) { dataStore.data.first() } ?: run {
            Log.w(TAG, "Game state read timed out after $readTimeout; falling back to empty state")
            emptyPreferences()
        }
    } catch (e: IOException) {
        // L4: was silently swallowed — a persistently failing store used to
        // degrade to "round never restores" with zero signal for device QA.
        Log.w(TAG, "Failed to read game state; falling back to empty state", e)
        emptyPreferences()
    }

    private suspend fun write(block: (MutablePreferences) -> Unit) {
        try {
            dataStore.edit(block)
        } catch (e: IOException) {
            Log.w(TAG, "Failed to persist game state; change was not saved", e)
        }
    }

    /** Rounds saved without an id, or with an impossible one, load as unknown. */
    private fun parseRoundId(raw: Long?): Long = raw?.takeIf { it > 0 } ?: UNKNOWN_ROUND_ID

    /** 81 comma-separated ints, row-major; cell values 0 (empty) or 1..90. */
    private fun parseGrid(raw: String?): List<List<Int>>? {
        if (raw.isNullOrEmpty()) return null
        val nums = raw.split(",").map { it.toIntOrNull() ?: return null }
        if (nums.size != cells || nums.any { it !in 0..90 }) return null
        // L3: a real card never repeats a number; a tampered/corrupt file
        // could otherwise restore duplicate cells.
        val nonZero = nums.filter { it != 0 }
        if (nonZero.toSet().size != nonZero.size) return null
        return nums.chunked(CardGenerator.NUM_COLS)
    }

    /** 81-char row-major bitmask of '0'/'1'. */
    private fun parseCrossed(raw: String?): List<List<Boolean>>? {
        if (raw == null || raw.length != cells || raw.any { it != '0' && it != '1' }) return null
        return raw.map { it == '1' }.chunked(CardGenerator.NUM_COLS)
    }

    /** Comma-separated ints, each in 1..90, no duplicates. Empty string = empty list. */
    private fun parseNumberList(raw: String?): List<Int>? {
        if (raw == null) return null
        if (raw.isEmpty()) return emptyList()
        val nums = raw.split(",").map { it.toIntOrNull() ?: return null }
        if (nums.any { it !in 1..90 }) return null
        // L3: reject duplicates rather than silently accepting them — a
        // repeated `called`/`remaining` entry would double-cross a cell.
        if (nums.toSet().size != nums.size) return null
        return nums
    }

    /**
     * L3: [called] and [remaining] must be disjoint and together cover
     * exactly 1..90 (every number in range appears exactly once across the
     * two lists). [parseNumberList] already rejects duplicates and
     * out-of-range values within each list individually, so checking the
     * combined size against 90 is sufficient to also catch an overlap
     * between the two lists.
     */
    private fun isCompleteDeckPartition(called: List<Int>, remaining: List<Int>): Boolean {
        val total = called.size + remaining.size
        if (total != DECK_SIZE) return false
        val combined = HashSet<Int>(total)
        combined.addAll(called)
        combined.addAll(remaining)
        return combined.size == total
    }

    private companion object {
        const val DECK_SIZE = 90
        const val TAG = "GameStateRepository"
    }
}
