package com.miti99.loto.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfettiPieceTest {

    private val pieces = List(12, ConfettiPiece::of)

    @Test
    fun `pieces cover the whole width`() {
        val quarters = pieces.map { (it.x * 4).toInt() }.toSet()
        assertEquals(setOf(0, 1, 2, 3), quarters)
        assertTrue(pieces.all { it.x in 0f..0.92f })
    }

    @Test
    fun `neighbours in x do not fall in order`() {
        // On a diagonal the delays, read left to right, only go one way.
        val delays = pieces.sortedBy { it.x }.map { it.delayMs }
        val turns = delays.zipWithNext { a, b -> b > a }.zipWithNext().count { (a, b) -> a != b }
        assertTrue("delays left to right: $delays", turns >= 4)
    }

    @Test
    fun `delay, drift and duration differ from piece to piece`() {
        assertEquals(12, pieces.map { it.delayMs }.toSet().size)
        assertEquals(12, pieces.map { it.drift }.toSet().size)
        assertEquals(12, pieces.map { it.durationMs }.toSet().size)
    }
}
