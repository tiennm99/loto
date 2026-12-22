package com.miti99.loto.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Twins of `web/src/lib/voice.test.js` against the recording fake — the
 * cancellation and chờ-sequencing contracts the production player must obey.
 */
class VoicePlayerTest {

    @Test
    fun `cancel clears the active clip`() {
        val player = FakeVoicePlayer()
        player.playNumber(7)
        assertEquals(listOf("7"), player.active)
        player.cancel()
        assertNull(player.active)
    }

    @Test
    fun `a second playNumber cancels the first`() {
        val player = FakeVoicePlayer()
        player.playNumber(3)
        player.playNumber(5)
        assertEquals(listOf(listOf("3"), listOf("5")), player.utterances)
        // Only the second utterance is in flight.
        assertEquals(listOf("5"), player.active)
    }

    @Test
    fun `playWaiting plays only cho when voiceWaitingNumber is off`() {
        val player = FakeVoicePlayer()
        player.playWaiting(42, voiceWaitingNumber = false, modeIsBoth = false)
        assertEquals(listOf(listOf("cho")), player.utterances)
    }

    @Test
    fun `playWaiting chains cho then number when voiceWaitingNumber is on`() {
        val player = FakeVoicePlayer()
        player.playWaiting(42, voiceWaitingNumber = true, modeIsBoth = false)
        assertEquals(listOf(listOf("cho", "42")), player.utterances)
    }

    @Test
    fun `playWaiting suppresses trailing number in both mode even when flag is on`() {
        val player = FakeVoicePlayer()
        player.playWaiting(42, voiceWaitingNumber = true, modeIsBoth = true)
        assertEquals(listOf(listOf("cho")), player.utterances)
    }

    @Test
    fun `playBingo speaks the kinh clip`() {
        val player = FakeVoicePlayer()
        player.playBingo()
        assertEquals(listOf(listOf("kinh")), player.utterances)
    }

    @Test
    fun `an event waits behind the number being read out`() {
        val player = FakeVoicePlayer()
        player.playNumber(51)
        player.playWaiting(70, voiceWaitingNumber = false, modeIsBoth = true)
        assertEquals(listOf("51", "cho"), player.active)
    }

    @Test
    fun `kinh replaces a waiting cho, and cho never replaces a waiting kinh`() {
        val player = FakeVoicePlayer()
        player.playNumber(51)
        player.playWaiting(70, voiceWaitingNumber = false, modeIsBoth = true)
        player.playBingo()
        assertEquals(listOf("51", "kinh"), player.active)
        player.playWaiting(70, voiceWaitingNumber = false, modeIsBoth = true)
        assertEquals(listOf("51", "kinh"), player.active)
    }

    @Test
    fun `the next number replaces the whole queue`() {
        val player = FakeVoicePlayer()
        player.playNumber(51)
        player.playBingo()
        player.playNumber(8)
        assertEquals(listOf("8"), player.active)
    }

    @Test
    fun `an event plays at once when no drawn number is being read out`() {
        val player = FakeVoicePlayer()
        // Idle.
        player.playWaiting(42, voiceWaitingNumber = true, modeIsBoth = false)
        assertEquals(listOf("cho", "42"), player.active)
        // Another event, even while its own number clip plays.
        player.finishClip()
        player.playBingo()
        assertEquals(listOf("kinh"), player.active)
        // A number that has finished and handed over to its event.
        player.playNumber(51)
        player.playBingo()
        player.finishClip()
        player.playWaiting(70, voiceWaitingNumber = false, modeIsBoth = false)
        assertEquals(listOf("cho"), player.active)
    }

    @Test
    fun `an event starts where the number's speech ends, never before the clip`() {
        assertEquals(1026L, speechEndMs(1776))
        assertEquals(0L, speechEndMs(400))
    }
}
