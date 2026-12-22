package com.miti99.loto

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.miti99.loto.ui.WindowLayout
import com.miti99.loto.ui.stickyOffset
import com.miti99.loto.ui.player.cardDigitSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Which windows get two columns, and the arithmetic behind the sticky caller bar. */
@RunWith(AndroidJUnit4::class)
class PageLayoutTest {

    private fun layout(width: Int, height: Int) = WindowLayout.of(width.dp, height.dp, 48.dp)

    @Test
    fun phonesAndSmallTabletsInPortraitStack() {
        assertFalse(layout(390, 844).wide)
        assertFalse(layout(600, 960).wide)
        assertFalse(layout(839, 1200).wide)
    }

    @Test
    fun largeWindowsAndLandscapePhonesAreWide() {
        assertTrue(layout(840, 1200).wide)
        assertTrue(layout(1280, 800).wide)
        assertTrue(layout(844, 390).landscapePhone)
        assertTrue(layout(640, 360).wide)
        assertFalse(layout(1280, 800).landscapePhone)
    }

    @Test
    fun stickyItemFollowsTheViewportInsideItsContainer() {
        // Above its natural place it does not move.
        assertEquals(0, stickyOffset(scroll = 50, itemTop = 100, itemHeight = 60, containerBottom = 1000))
        assertEquals(200, stickyOffset(scroll = 300, itemTop = 100, itemHeight = 60, containerBottom = 1000))
        // It stops at the bottom of the container.
        assertEquals(840, stickyOffset(scroll = 5000, itemTop = 100, itemHeight = 60, containerBottom = 1000))
        // Not measured yet, or taller than the container.
        assertEquals(0, stickyOffset(scroll = 300, itemTop = 100, itemHeight = 60, containerBottom = 0))
    }

    @Test
    fun cardDigitsNeverOutgrowTheirCell() {
        assertEquals(22f, cardDigitSize(360.dp, textScale = 1f).value, 0.01f)
        assertEquals(27f, cardDigitSize(300.dp, textScale = 1.3f).value, 0.01f)
        assertEquals(48f, cardDigitSize(800.dp, textScale = 1f).value, 0.01f)
    }
}
