package com.miti99.loto.state

import com.miti99.loto.InMemoryDataStore
import com.miti99.loto.audio.FakeVoicePlayer
import com.miti99.loto.game.CardGenerator
import com.miti99.loto.game.DrawDeck
import com.miti99.loto.settings.AppMode
import com.miti99.loto.settings.Settings
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Both ViewModels over one store and one announcer, as the app wires them.
 * Main is an unconfined dispatcher here, so the player reacts to a draw
 * inside the state publish itself, the way `Main.immediate` collectors do
 * on a device; a queueing dispatcher would hide ordering bugs between them.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HostAndPlayerRoundTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val card = CardGenerator.generateGrid(Random(11))
    private val firstRow = card[0].filter { it > 0 }

    private val bothMode = Settings(
        voice = "hoai-my",
        mode = AppMode.BOTH,
        autoCallEnabled = true,
        autoCallSpeed = 2,
    )

    private class Table(
        val repository: GameStateRepository,
        val settings: MutableStateFlow<Settings>,
        val store: MasterStore,
        val voice: FakeVoicePlayer,
        val host: MasterPanelViewModel,
        val player: PlayerBoardViewModel,
    )

    /** A restored round: [called] already drawn, [next] drawn first. */
    private suspend fun TestScope.liveRound(
        called: List<Int>,
        next: List<Int>,
        marked: List<Int> = called,
        cardRound: Long = UNKNOWN_ROUND_ID,
        roundId: Long = UNKNOWN_ROUND_ID,
    ): Table {
        val repository = GameStateRepository(InMemoryDataStore())
        repository.savePlayerState(
            PlayerRoundState(card, card.map { row -> row.map { it in marked } }, emptySet(), cardRound),
        )
        val rest = (1..90).filterNot { it in called || it in next }
        repository.saveMasterState(MasterRoundState(called, next + rest, roundId))
        val store = MasterStore(repository, backgroundScope, DrawDeck(Random(7)))
        store.restore()
        val settings = MutableStateFlow(bothMode)
        val voice = FakeVoicePlayer()
        val host = MasterPanelViewModel(store, settings, voice)
        val player = PlayerBoardViewModel(repository, store, settings, voice, dispatcher)
        runCurrent()
        return Table(repository, settings, store, voice, host, player)
    }

    @Test
    fun `the drawn number is announced before the Kinh it causes`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(4), next = listOf(firstRow[4]))
        table.host.drawNext()
        runCurrent()
        assertEquals(
            listOf(listOf(firstRow[4].toString()), listOf("kinh")),
            table.voice.utterances,
        )
    }

    @Test
    fun `the drawn number is announced before the Chờ it causes`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(3), next = listOf(firstRow[3]))
        table.host.drawNext()
        runCurrent()
        assertEquals(
            listOf(listOf(firstRow[3].toString()), listOf("cho")),
            table.voice.utterances,
        )
    }

    @Test
    fun `auto-call stops for good when a player row completes in both mode`() =
        runTest(dispatcher) {
            val table = liveRound(called = firstRow.take(4), next = listOf(firstRow[4]))
            table.host.toggleAuto()
            advanceTimeBy(2001)
            assertEquals(5, table.store.state.value.called.size)
            assertTrue(table.player.uiState.value.showCongrats)
            assertFalse(table.host.autoRunning.value)

            table.player.dismissCongrats()
            advanceTimeBy(60_000)
            assertEquals(5, table.store.state.value.called.size)

            // The caller can start it again.
            table.host.toggleAuto()
            advanceTimeBy(2001)
            assertEquals(6, table.store.state.value.called.size)
        }

    @Test
    fun `a Chờ does not stop auto-call`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(3), next = listOf(firstRow[3]))
        table.host.toggleAuto()
        advanceTimeBy(2001)
        assertTrue(table.host.autoRunning.value)
    }

    @Test
    fun `a new round started in master mode clears the card once both mode returns`() =
        runTest(dispatcher) {
            val table = liveRound(called = emptyList(), next = firstRow)
            table.host.newGame()
            repeat(30) { table.host.drawNext() }
            table.settings.value = bothMode.copy(mode = AppMode.MASTER)
            table.host.newGame()
            repeat(3) { table.host.drawNext() }
            table.settings.value = bothMode
            runCurrent()

            val called = table.store.state.value.called
            assertEquals(3, called.size)
            assertEquals(
                card.map { row -> row.map { it in called } },
                table.player.uiState.value.crossed,
            )
        }

    @Test
    fun `calls made in master mode are marked once both mode returns`() = runTest(dispatcher) {
        val table = liveRound(called = emptyList(), next = firstRow, roundId = 500)
        table.host.drawNext()
        table.settings.value = bothMode.copy(mode = AppMode.MASTER)
        repeat(2) { table.host.drawNext() }
        table.settings.value = bothMode
        runCurrent()
        assertEquals(
            card.map { row -> row.map { it in firstRow.take(3) } },
            table.player.uiState.value.crossed,
        )
    }

    @Test
    fun `clearing a card does not announce a won row again`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(4), next = listOf(firstRow[4]))
        table.host.drawNext()
        table.player.dismissCongrats()
        table.host.toggleAuto()
        table.player.clearMarks()
        runCurrent()
        assertFalse(table.player.uiState.value.showCongrats)
        assertTrue(table.host.autoRunning.value)
        assertEquals(5, table.player.uiState.value.crossed.flatten().count { it })
    }

    @Test
    fun `a Kinh takes away the Chờ toast that led to it`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(3), next = firstRow.drop(3))
        table.host.drawNext()
        assertEquals(firstRow[4], table.player.uiState.value.waitingNumber)
        table.host.drawNext()
        assertTrue(table.player.uiState.value.showCongrats)
        assertNull(table.player.uiState.value.waitingNumber)
    }

    @Test
    fun `a Kinh in both mode tells which numbers were called`() = runTest(dispatcher) {
        val fair = liveRound(called = firstRow.take(4), next = listOf(firstRow[4]))
        fair.host.drawNext()
        assertEquals(firstRow, fair.player.uiState.value.congratsNumbers)
        assertEquals(emptyList<Int>(), fair.player.uiState.value.congratsUncalled)

        // Marked by hand without having been called.
        val wrong = liveRound(called = firstRow.take(4), next = emptyList())
        wrong.player.onCellClick(0, card[0].indexOf(firstRow[4]))
        assertTrue(wrong.player.uiState.value.showCongrats)
        assertEquals(listOf(firstRow[4]), wrong.player.uiState.value.congratsUncalled)
    }

    @Test
    fun `a Kinh in player mode does not claim to know the calls`() = runTest(dispatcher) {
        val table = liveRound(called = emptyList(), next = emptyList(), marked = firstRow.take(4))
        table.settings.value = bothMode.copy(mode = AppMode.PLAYER)
        table.player.onCellClick(0, card[0].indexOf(firstRow[4]))
        assertEquals(firstRow, table.player.uiState.value.congratsNumbers)
        assertNull(table.player.uiState.value.congratsUncalled)
    }

    @Test
    fun `a card that never followed a round adopts it and keeps its marks`() =
        runTest(dispatcher) {
            val table = liveRound(
                called = firstRow.take(1),
                next = emptyList(),
                marked = firstRow.take(3),
                roundId = 500,
            )
            assertEquals(3, table.player.uiState.value.crossed.flatten().count { it })
            assertEquals(500L, table.repository.loadPlayerState()?.cardRound)
        }

    @Test
    fun `a restored card from another round is cleared and follows the current one`() =
        runTest(dispatcher) {
            val table = liveRound(
                called = firstRow.take(1),
                next = emptyList(),
                marked = firstRow,
                cardRound = 400,
                roundId = 500,
            )
            assertEquals(
                card.map { row -> row.map { it == firstRow[0] } },
                table.player.uiState.value.crossed,
            )
            assertEquals(500L, table.repository.loadPlayerState()?.cardRound)
        }

    @Test
    fun `a round saved without an id leaves the card alone`() = runTest(dispatcher) {
        val table = liveRound(
            called = firstRow.take(1),
            next = emptyList(),
            marked = firstRow.take(3),
            cardRound = 400,
        )
        assertEquals(3, table.player.uiState.value.crossed.flatten().count { it })
    }

    @Test
    fun `a new round also clears marks made before anything was drawn`() = runTest(dispatcher) {
        val table = liveRound(called = emptyList(), next = emptyList(), roundId = 500)
        table.player.onCellClick(0, card[0].indexOf(firstRow[0]))
        assertTrue(table.player.uiState.value.hasMarks)
        table.host.newGame()
        assertFalse(table.player.uiState.value.hasMarks)
    }

    @Test
    fun `in player mode a new host round leaves the marks alone`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(2), next = emptyList(), roundId = 500)
        table.settings.value = bothMode.copy(mode = AppMode.PLAYER)
        table.host.newGame()
        assertEquals(2, table.player.uiState.value.crossed.flatten().count { it })
    }

    @Test
    fun `a new card and a clear in both mode record the round they follow`() =
        runTest(dispatcher) {
            val table = liveRound(called = emptyList(), next = emptyList(), cardRound = 400)
            table.host.newGame()
            val round = table.store.state.value.roundId
            table.player.generate()
            runCurrent()
            assertEquals(round, table.repository.loadPlayerState()?.cardRound)

            table.settings.value = bothMode.copy(mode = AppMode.MASTER)
            table.host.newGame()
            table.settings.value = bothMode
            table.player.clearMarks()
            runCurrent()
            assertEquals(
                table.store.state.value.roundId,
                table.repository.loadPlayerState()?.cardRound,
            )
        }

    @Test
    fun `a new round closes the Kinh dialog of the finished one`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(4), next = listOf(firstRow[4]))
        table.host.drawNext()
        assertTrue(table.player.uiState.value.showCongrats)
        table.host.newGame()
        assertFalse(table.player.uiState.value.showCongrats)
    }

    private fun Table.undo() = host.undoLast(store.state.value.called.last())

    @Test
    fun `undoing a call unmarks it and its Kinh is announced again later`() =
        runTest(dispatcher) {
            val table = liveRound(
                called = firstRow.take(4),
                next = listOf(firstRow[4]),
                cardRound = 500,
                roundId = 500,
            )
            table.host.drawNext()
            table.player.dismissCongrats()
            table.voice.utterances.clear()

            table.undo()
            runCurrent()
            val state = table.player.uiState.value
            assertEquals(card.map { row -> row.map { it in firstRow.take(4) } }, state.crossed)
            assertFalse(state.rowComplete[0])
            assertEquals(1, state.waitingCells.size)
            assertNull(state.waitingNumber)
            assertEquals(emptyList<List<String>>(), table.voice.utterances)
            assertEquals(state.crossed, table.repository.loadPlayerState()?.crossed)
            // Still the same round, so nothing else was cleared.
            assertEquals(500L, table.repository.loadPlayerState()?.cardRound)

            table.player.onCellClick(0, card[0].indexOf(firstRow[4]))
            assertTrue(table.player.uiState.value.showCongrats)
            assertEquals(listOf(listOf("kinh")), table.voice.utterances)
        }

    @Test
    fun `undoing a call that made a row wait takes the Chờ away`() = runTest(dispatcher) {
        val table = liveRound(called = firstRow.take(3), next = listOf(firstRow[3]))
        table.host.drawNext()
        assertEquals(firstRow[4], table.player.uiState.value.waitingNumber)
        table.undo()
        assertNull(table.player.uiState.value.waitingNumber)
        assertTrue(table.player.uiState.value.waitingCells.isEmpty())
    }

    @Test
    fun `undoing a call does not mark calls skipped before entering both mode`() =
        runTest(dispatcher) {
            val offCard = (1..90).first { it !in card.flatten() }
            val table = liveRound(
                called = emptyList(),
                next = firstRow + offCard,
                roundId = 500,
            )
            table.settings.value = bothMode.copy(mode = AppMode.PLAYER)
            repeat(5) { table.host.drawNext() }
            table.settings.value = bothMode
            table.host.drawNext()
            table.voice.utterances.clear()

            table.undo()
            runCurrent()
            assertEquals(firstRow, table.store.state.value.called)
            assertFalse(table.player.uiState.value.hasMarks)
            assertFalse(table.player.uiState.value.showCongrats)
            assertEquals(emptyList<List<String>>(), table.voice.utterances)
        }

    @Test
    fun `an untick of a call undone in master mode goes, also on a card of no round`() =
        runTest(dispatcher) {
            val table = liveRound(
                called = firstRow.take(1),
                next = emptyList(),
                roundId = 500,
            )
            table.settings.value = bothMode.copy(mode = AppMode.PLAYER)
            table.player.clearMarks()
            val col = card[0].indexOf(firstRow[0])
            repeat(2) { table.player.onCellClick(0, col) }
            assertEquals(setOf(firstRow[0]), table.repository.loadPlayerState()?.manualUnticks)

            table.settings.value = bothMode.copy(mode = AppMode.MASTER)
            table.undo()
            assertEquals(emptySet<Int>(), table.repository.loadPlayerState()?.manualUnticks)
        }

    @Test
    fun `undoing the only call keeps marks made by hand`() = runTest(dispatcher) {
        val table = liveRound(
            called = emptyList(),
            next = listOf(firstRow[0]),
            marked = firstRow.drop(3),
            roundId = 500,
        )
        table.host.drawNext()
        table.undo()
        assertEquals(
            card.map { row -> row.map { it in firstRow.drop(3) } },
            table.player.uiState.value.crossed,
        )
    }

    @Test
    fun `a number undone and called again is marked again, also after an untick`() =
        runTest(dispatcher) {
            val table = liveRound(called = (1..89).filter { it != firstRow[0] }, next = emptyList())
            // Two numbers are left; draw until the one on the card has come.
            while (firstRow[0] !in table.store.state.value.called) table.host.drawNext()
            table.player.dismissCongrats()
            val col = card[0].indexOf(firstRow[0])
            table.player.onCellClick(0, col)
            while (firstRow[0] in table.store.state.value.called) table.undo()
            assertEquals(emptySet<Int>(), table.repository.loadPlayerState()?.manualUnticks)

            while (firstRow[0] !in table.store.state.value.called) table.host.drawNext()
            assertTrue(table.player.uiState.value.crossed[0][col])
        }

    @Test
    fun `a call undone in master mode is not marked once both mode returns`() =
        runTest(dispatcher) {
            val table = liveRound(
                called = emptyList(),
                next = firstRow,
                cardRound = 500,
                roundId = 500,
            )
            repeat(2) { table.host.drawNext() }
            table.settings.value = bothMode.copy(mode = AppMode.MASTER)
            table.undo()
            table.settings.value = bothMode
            runCurrent()
            assertEquals(
                card.map { row -> row.map { it == firstRow[0] } },
                table.player.uiState.value.crossed,
            )
        }

    @Test
    fun `marks made by hand on a card made outside both mode survive entering it`() =
        runTest(dispatcher) {
            val playerMode = bothMode.copy(mode = AppMode.PLAYER)
            for (makeBlank in listOf(PlayerBoardViewModel::generate, PlayerBoardViewModel::clearMarks)) {
                val table = liveRound(called = emptyList(), next = emptyList(), cardRound = 400, roundId = 400)
                table.settings.value = playerMode
                makeBlank(table.player)
                runCurrent()
                assertEquals(UNKNOWN_ROUND_ID, table.repository.loadPlayerState()?.cardRound)

                table.settings.value = bothMode.copy(mode = AppMode.MASTER)
                table.host.newGame()
                table.settings.value = playerMode
                val grid = table.player.uiState.value.grid!!
                for (col in 0..8) table.player.onCellClick(1, col)
                val marked = table.player.uiState.value.crossed
                assertEquals(5, marked.flatten().count { it })

                table.settings.value = bothMode
                runCurrent()
                assertEquals(grid, table.player.uiState.value.grid)
                assertEquals(marked, table.player.uiState.value.crossed)
            }
        }
}
