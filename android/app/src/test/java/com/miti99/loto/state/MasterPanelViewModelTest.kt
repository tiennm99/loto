package com.miti99.loto.state

import com.miti99.loto.InMemoryDataStore
import com.miti99.loto.audio.FakeVoicePlayer
import com.miti99.loto.settings.AppMode
import com.miti99.loto.settings.Settings
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

@OptIn(ExperimentalCoroutinesApi::class)
class MasterPanelViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class Env(
        val masterStore: MasterStore,
        val repository: GameStateRepository,
        val settings: MutableStateFlow<Settings>,
        val voice: FakeVoicePlayer,
        val viewModel: MasterPanelViewModel,
    )

    private fun TestScope.env(initial: Settings): Env {
        val repository = GameStateRepository(InMemoryDataStore())
        val masterStore = MasterStore(repository, backgroundScope, DrawDeckSeeded)
        val settings = MutableStateFlow(initial)
        val voice = FakeVoicePlayer()
        val viewModel = MasterPanelViewModel(masterStore, settings, voice) { clockMs }
        runCurrent() // start the ticker collector
        return Env(masterStore, repository, settings, voice, viewModel)
    }

    /** What the ViewModel reads as "now" when spacing manual draws. */
    private var clockMs = 0L

    private val autoSettings =
        Settings(
            voice = "hoai-my",
            mode = AppMode.MASTER,
            autoCallEnabled = true,
            autoCallSpeed = 2,
        )

    @Test
    fun `auto-call draws one number per interval`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        env.viewModel.toggleAuto()
        runCurrent()

        advanceTimeBy(2001)
        assertEquals(1, env.masterStore.state.value.called.size)
        advanceTimeBy(6000)
        assertEquals(4, env.masterStore.state.value.called.size)
        // Each draw was announced (master voice defaults on).
        assertEquals(4, env.voice.utterances.size)
    }

    @Test
    fun `mid-run speed change re-arms without double-ticking`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        env.viewModel.toggleAuto()
        runCurrent()

        advanceTimeBy(1000) // halfway through the 2s tick
        assertEquals(0, env.masterStore.state.value.called.size)

        env.settings.value = autoSettings.copy(autoCallSpeed = 5)
        runCurrent()
        // The old 2s timer must be gone…
        advanceTimeBy(2001)
        assertEquals(0, env.masterStore.state.value.called.size)
        // …and the new 5s cadence takes over (restarted at the change).
        advanceTimeBy(3000)
        assertEquals(1, env.masterStore.state.value.called.size)
    }

    @Test
    fun `auto-call stops immediately when a draw exhausts the deck (L5)`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.repository.saveMasterState(
            MasterRoundState(called = (1..89).toList(), remaining = listOf(90)),
        )
        env.masterStore.restore()
        env.viewModel.toggleAuto()
        runCurrent()

        advanceTimeBy(2001)
        assertEquals(90, env.masterStore.state.value.called.size)
        // L5: the draw that exhausts the deck must flip autoRunning off
        // right away (inside drawNext()) rather than waiting for a next
        // tick that never comes once the "Dừng" button is hidden by the
        // UI's remaining-empty guard — and toggleAuto() can no longer
        // reach it either, since it early-returns while remaining is
        // empty.
        assertFalse(env.viewModel.autoRunning.value)
        // Stays false — no spurious re-arm on a later tick.
        advanceTimeBy(2001)
        assertFalse(env.viewModel.autoRunning.value)
    }

    @Test
    fun `manual drawNext exhausting the deck leaves autoRunning false (L5)`() =
        runTest(dispatcher) {
            val env = env(autoSettings.copy(autoCallEnabled = false))
            env.repository.saveMasterState(
                MasterRoundState(called = (1..89).toList(), remaining = listOf(90)),
            )
            env.masterStore.restore()
            env.viewModel.drawNext() // manual "Xổ số" draw, no auto-call involved
            runCurrent()
            assertEquals(90, env.masterStore.state.value.called.size)
            assertFalse(env.viewModel.autoRunning.value)
        }

    @Test
    fun `disabling the auto setting mid-run stops the run`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        env.viewModel.toggleAuto()
        runCurrent()
        assertTrue(env.viewModel.autoRunning.value)

        env.settings.value = autoSettings.copy(autoCallEnabled = false)
        runCurrent()
        assertFalse(env.viewModel.autoRunning.value)
        advanceTimeBy(10_000)
        assertEquals(0, env.masterStore.state.value.called.size)
    }

    @Test
    fun `toggleAuto no-ops when no numbers remain`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.viewModel.toggleAuto() // no game yet — remaining is empty
        runCurrent()
        assertFalse(env.viewModel.autoRunning.value)
    }

    @Test
    fun `newGame stops auto, cancels voice, and refills the deck`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        env.viewModel.toggleAuto()
        runCurrent()

        env.viewModel.newGame()
        runCurrent()
        assertFalse(env.viewModel.autoRunning.value)
        assertEquals(emptyList<Int>(), env.masterStore.state.value.called)
        assertEquals(90, env.masterStore.state.value.remaining.size)
    }

    @Test
    fun `backgrounding pauses auto-call and returning resumes it`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        env.viewModel.toggleAuto()
        runCurrent()
        advanceTimeBy(2001)
        assertEquals(1, env.masterStore.state.value.called.size)

        env.viewModel.setForeground(false)
        runCurrent()
        // No draws while backgrounded — but autoRunning stays on.
        advanceTimeBy(10_000)
        assertEquals(1, env.masterStore.state.value.called.size)
        assertTrue(env.viewModel.autoRunning.value)

        env.viewModel.setForeground(true)
        runCurrent()
        advanceTimeBy(2001)
        assertEquals(2, env.masterStore.state.value.called.size)
    }

    @Test
    fun `drawNext announces only when the master voice is enabled`() = runTest(dispatcher) {
        val env = env(autoSettings.copy(voiceEnabledMaster = false))
        env.masterStore.startNewGame()
        env.viewModel.drawNext()
        runCurrent()
        assertEquals(1, env.masterStore.state.value.called.size)
        assertEquals(0, env.voice.utterances.size)
        assertEquals(1, env.viewModel.tickKey.value)
    }

    @Test
    fun `switching to player mode stops auto-call and silences it`() = runTest(dispatcher) {
        for (hostMode in listOf(AppMode.MASTER, AppMode.BOTH)) {
            val env = env(autoSettings.copy(mode = hostMode))
            env.masterStore.startNewGame()
            env.viewModel.toggleAuto()
            runCurrent()
            advanceTimeBy(2001)
            assertEquals(1, env.masterStore.state.value.called.size)

            env.settings.value = autoSettings.copy(mode = AppMode.PLAYER)
            runCurrent()
            assertFalse(env.viewModel.autoRunning.value)
            assertNull(env.voice.active)

            // No draw while hidden, and none on return until it is started again.
            advanceTimeBy(60_000)
            env.settings.value = autoSettings.copy(mode = hostMode)
            runCurrent()
            advanceTimeBy(60_000)
            assertEquals(1, env.masterStore.state.value.called.size)
        }
    }

    @Test
    fun `moving between the two host modes keeps auto-call running`() = runTest(dispatcher) {
        val table = env(autoSettings)
        table.masterStore.startNewGame()
        table.viewModel.toggleAuto()
        runCurrent()
        advanceTimeBy(1000)
        table.settings.value = autoSettings.copy(mode = AppMode.BOTH)
        runCurrent()
        // Neither stopped nor re-armed: the 2s tick lands on time.
        advanceTimeBy(1001)
        assertEquals(1, table.masterStore.state.value.called.size)
        assertTrue(table.viewModel.autoRunning.value)
    }

    @Test
    fun `open settings pause auto-call and closing them starts a full interval`() =
        runTest(dispatcher) {
            val table = env(autoSettings)
            table.masterStore.startNewGame()
            table.viewModel.toggleAuto()
            runCurrent()
            advanceTimeBy(1500)

            table.viewModel.setSettingsOpen(true)
            runCurrent()
            advanceTimeBy(60_000)
            assertEquals(0, table.masterStore.state.value.called.size)
            assertTrue(table.viewModel.autoRunning.value)
            assertEquals(0, table.voice.cancelCount)

            val armedBefore = table.viewModel.armKey.value
            table.viewModel.setSettingsOpen(false)
            runCurrent()
            assertEquals(armedBefore + 1, table.viewModel.armKey.value)
            advanceTimeBy(1999)
            assertEquals(0, table.masterStore.state.value.called.size)
            advanceTimeBy(2)
            assertEquals(1, table.masterStore.state.value.called.size)
        }

    @Test
    fun `returning to the foreground does not resume while settings are open`() =
        runTest(dispatcher) {
            val table = env(autoSettings)
            table.masterStore.startNewGame()
            table.viewModel.toggleAuto()
            table.viewModel.setSettingsOpen(true)
            table.viewModel.setForeground(false)
            runCurrent()
            table.viewModel.setForeground(true)
            runCurrent()
            advanceTimeBy(60_000)
            assertEquals(0, table.masterStore.state.value.called.size)
        }

    @Test
    fun `player mode chosen in the open settings stops auto-call at once`() =
        runTest(dispatcher) {
            val table = env(autoSettings)
            table.masterStore.startNewGame()
            table.viewModel.toggleAuto()
            table.viewModel.setSettingsOpen(true)
            runCurrent()
            table.settings.value = autoSettings.copy(mode = AppMode.PLAYER)
            runCurrent()
            assertFalse(table.viewModel.autoRunning.value)
        }

    @Test
    fun `armKey moves with every interval the ticker starts`() = runTest(dispatcher) {
        val table = env(autoSettings)
        table.masterStore.startNewGame()
        assertEquals(0, table.viewModel.armKey.value)
        table.viewModel.toggleAuto()
        runCurrent()
        assertEquals(1, table.viewModel.armKey.value)
        advanceTimeBy(2001) // one draw, next interval armed
        assertEquals(2, table.viewModel.armKey.value)

        table.viewModel.setForeground(false)
        runCurrent()
        assertEquals(2, table.viewModel.armKey.value)
        table.viewModel.setForeground(true)
        runCurrent()
        assertEquals(3, table.viewModel.armKey.value)
    }

    @Test
    fun `a second manual draw within 600ms is ignored`() = runTest(dispatcher) {
        val table = env(autoSettings.copy(autoCallEnabled = false))
        table.masterStore.startNewGame()
        val called = { table.masterStore.state.value.called.size }

        table.viewModel.drawManually()
        assertEquals(1, called())
        clockMs = 599
        table.viewModel.drawManually()
        assertEquals(1, called())
        // An ignored tap does not extend the wait.
        clockMs = 600
        table.viewModel.drawManually()
        assertEquals(2, called())
    }

    @Test
    fun `a new round accepts its first manual draw at once`() = runTest(dispatcher) {
        val table = env(autoSettings.copy(autoCallEnabled = false))
        table.viewModel.newGame()
        table.viewModel.drawManually()
        table.viewModel.newGame()
        table.viewModel.drawManually()
        assertEquals(1, table.masterStore.state.value.called.size)
    }

    private companion object {
        val DrawDeckSeeded get() = com.miti99.loto.game.DrawDeck(Random(1234))
    }

    @Test
    fun `undo takes back the last number in silence and stops auto-call`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        env.viewModel.toggleAuto()
        advanceTimeBy(4001)
        val called = env.masterStore.state.value.called
        assertEquals(2, called.size)

        env.viewModel.undoLast(called.last())
        assertEquals(called.dropLast(1), env.masterStore.state.value.called)
        // The clip of the number is cut off and nothing replaces it.
        assertNull(env.voice.active)
        assertEquals(2, env.voice.utterances.size)

        advanceTimeBy(60_000)
        assertFalse(env.viewModel.autoRunning.value)
        assertEquals(1, env.masterStore.state.value.called.size)
    }

    @Test
    fun `confirming the same undo twice takes back one number`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        repeat(3) { env.viewModel.drawNext() }
        val last = env.masterStore.state.value.called.last()
        repeat(2) { env.viewModel.undoLast(last) }
        assertEquals(2, env.masterStore.state.value.called.size)
    }

    @Test
    fun `undo after the last number makes the round live again`() = runTest(dispatcher) {
        val env = env(autoSettings)
        env.masterStore.startNewGame()
        repeat(90) { env.viewModel.drawNext() }
        val last = env.masterStore.state.value.called.last()

        env.viewModel.undoLast(last)
        assertEquals(listOf(last), env.masterStore.state.value.remaining)
        env.viewModel.toggleAuto()
        advanceTimeBy(2001)
        assertEquals(90, env.masterStore.state.value.called.size)
    }
}
