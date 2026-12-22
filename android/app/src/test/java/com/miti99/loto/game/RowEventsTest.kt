package com.miti99.loto.game

import com.miti99.loto.game.RowEvents.Trackers
import com.miti99.loto.game.RowEvents.Waiting
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RowEventsTest {

    private val grid = CardGenerator.generateGrid(Random(3))

    private fun row(r: Int) = grid[r].filter { it > 0 }

    private fun marks(vararg numbers: Int) = grid.map { row -> row.map { it in numbers } }

    private fun marks(numbers: List<Int>) = marks(*numbers.toIntArray())

    @Test
    fun `complete, untick, complete yields two Kinh events and no Chờ`() {
        val first = RowEvents.detect(grid, marks(row(0)), Trackers())
        assertEquals(0, first.kinhRow)

        val undone = RowEvents.detect(grid, marks(row(0).drop(1)), first.trackers)
        assertNull(undone.kinhRow)
        assertEquals(emptyList<Waiting>(), undone.newlyWaiting)

        val again = RowEvents.detect(grid, marks(row(0)), undone.trackers)
        assertEquals(0, again.kinhRow)
    }

    @Test
    fun `an unchanged board raises nothing twice`() {
        val board = marks(row(0) + row(1).take(4))
        val first = RowEvents.detect(grid, board, Trackers())
        assertEquals(0, first.kinhRow)
        assertEquals(listOf(Waiting(1, row(1)[4])), first.newlyWaiting)

        val second = RowEvents.detect(grid, board, first.trackers)
        assertNull(second.kinhRow)
        assertEquals(emptyList<Waiting>(), second.newlyWaiting)
    }

    @Test
    fun `a row that drops to two missing numbers may announce Chờ again`() {
        val waiting = RowEvents.detect(grid, marks(row(0).take(4)), Trackers())
        assertEquals(1, waiting.newlyWaiting.size)
        val dropped = RowEvents.detect(grid, marks(row(0).take(3)), waiting.trackers)
        val back = RowEvents.detect(grid, marks(row(0).take(4)), dropped.trackers)
        assertEquals(listOf(Waiting(0, row(0)[4])), back.newlyWaiting)
    }

    @Test
    fun `two rows completed by one change are one big celebration`() {
        val board = marks(row(2) + row(5))
        val first = RowEvents.detect(grid, board, Trackers())
        assertEquals(listOf(2, 5), first.completed)
        assertEquals(5, first.kinhRow)
        assertEquals(2, first.celebrationTier)
        val second = RowEvents.detect(grid, board, first.trackers)
        assertNull(second.kinhRow)
    }

    @Test
    fun `unticking one of two completed rows raises no Chờ`() {
        val first = RowEvents.detect(grid, marks(row(2) + row(5)), Trackers())
        val undone = RowEvents.detect(grid, marks(row(2) + row(5).drop(1)), first.trackers)
        assertNull(undone.kinhRow)
        assertEquals(emptyList<Waiting>(), undone.newlyWaiting)
    }

    @Test
    fun `the first Kinh is a big one only while another row waits`() {
        assertEquals(1, RowEvents.detect(grid, marks(row(0)), Trackers()).celebrationTier)
        assertEquals(
            2,
            RowEvents.detect(grid, marks(row(0) + row(1).take(4)), Trackers()).celebrationTier,
        )
    }

    @Test
    fun `a loaded board announces nothing for rows already complete or waiting`() {
        val board = marks(row(0) + row(1).take(4))
        val result = RowEvents.detect(grid, board, RowEvents.alreadyAnnounced(grid, board))
        assertNull(result.kinhRow)
        assertEquals(emptyList<Waiting>(), result.newlyWaiting)
    }
}
