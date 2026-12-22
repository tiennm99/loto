package com.miti99.loto.audio

/**
 * Recording fake for [VoicePlayerApi]. [utterances] logs every announcement
 * that is going to be heard unless something replaces it; [active] models the
 * in-flight utterance plus any event waiting behind it ([speak] replaces both
 * and [cancel] clears both). Clips play until [finishClip] is called.
 */
class FakeVoicePlayer : VoicePlayerApi {

    override var voiceId: String = "hoai-my"

    val utterances = mutableListOf<List<String>>()

    var active: List<String>? = null
        private set

    private var playingIndex = 0

    var released = false
        private set

    var cancelCount = 0
        private set

    override fun speak(clipNames: List<String>) {
        utterances.add(clipNames)
        active = clipNames
        playingIndex = 0
    }

    override fun speakEvent(clipNames: List<String>) {
        val playlist = active.orEmpty()
        val events = eventsAfterNumber(playlist, playingIndex.takeIf { active != null }, clipNames)
        if (events == null) {
            speak(clipNames)
        } else if (events != playlist.drop(1)) {
            utterances.add(clipNames)
            active = playlist.take(1) + events
        }
    }

    /** The clip playing now ends; the next queued one starts, if any. */
    fun finishClip() {
        val playlist = active ?: return
        playingIndex++
        if (playingIndex >= playlist.size) active = null
    }

    override fun cancel() {
        cancelCount++
        active = null
    }

    override fun release() {
        released = true
    }
}
