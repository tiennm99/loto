package com.miti99.loto.audio

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.PlayerMessage

/**
 * Playback abstraction the ViewModels depend on; unit tests substitute a
 * recording fake, the production implementation is [ExoVoicePlayer].
 *
 * Playback contract: clips never overlap. Every [speak] call replaces the
 * in-flight utterance and anything queued behind it. The only thing that may
 * wait its turn is one player event behind a drawn number, through
 * [speakEvent]. Switching the voice takes effect on the next utterance.
 */
interface VoicePlayerApi {
    /** The active voice id (folder slug under the assets root, i.e. `web/static/audio/`). */
    var voiceId: String

    /** Play [clipNames] as one gapless sequence, canceling any in-flight one. */
    fun speak(clipNames: List<String>)

    /**
     * Play a player event ("Chờ" / "Kinh"). While a drawn number is being
     * read out, the event waits for it to finish, so one draw is heard as
     * number then event; otherwise it plays at once like [speak]. At most one
     * event waits behind a number (see [eventsAfterNumber]).
     */
    fun speakEvent(clipNames: List<String>)

    /** Stop the in-flight utterance, if any. */
    fun cancel()

    /** Release playback resources; the instance is unusable afterwards. */
    fun release()
}

/** Announce a drawn number. */
fun VoicePlayerApi.playNumber(n: Int) = speak(listOf(n.toString()))

/**
 * Announce "Chờ", optionally chained with the awaited number.
 * Gating ported from the web's `playWaiting`: the trailing number is
 * suppressed in both mode — the master is already calling numbers aloud, so
 * "Chờ 42" right after a "33" call confuses listeners who can't tell which
 * number is the active draw.
 */
fun VoicePlayerApi.playWaiting(n: Int, voiceWaitingNumber: Boolean, modeIsBoth: Boolean) =
    speakEvent(waitingClips(n, voiceWaitingNumber, modeIsBoth))

/** Announce "Kinh" (row win). */
fun VoicePlayerApi.playBingo() = speakEvent(listOf(VoiceCatalog.CLIP_KINH))

/**
 * Pure queue rule of [VoicePlayerApi.speakEvent]: the event clips that must
 * follow the number being read out, or null when no number is, meaning
 * [event] plays at once.
 *
 * A drawn number is an utterance whose *first* clip is a number and is still
 * the one playing; the number in "Chờ 42" is part of an event, not a draw.
 * A newer event replaces the waiting one, except that "Chờ" never pushes out
 * a waiting "Kinh".
 *
 * @param playlist clips of the in-flight utterance, including any waiting event
 * @param playingIndex index of the clip playing now, or null when idle
 */
fun eventsAfterNumber(
    playlist: List<String>,
    playingIndex: Int?,
    event: List<String>,
): List<String>? {
    if (playingIndex != 0 || playlist.firstOrNull()?.toIntOrNull() == null) return null
    val waiting = playlist.drop(1)
    val keepsKinh = VoiceCatalog.CLIP_KINH in waiting && VoiceCatalog.CLIP_KINH !in event
    return if (keepsKinh) waiting else event
}

/**
 * Where the speech in a number clip ends. The bundled clips carry about 0.75s
 * of trailing silence; an event waiting behind a number starts here, or it
 * would lag and be cut off by the next number at fast auto-call speeds.
 */
fun speechEndMs(clipDurationMs: Long): Long =
    (clipDurationMs - TRAILING_SILENCE_MS).coerceAtLeast(0)

private const val TRAILING_SILENCE_MS = 750L

/** Pure clip-sequence rule for the chờ announcement (see [playWaiting]). */
fun waitingClips(n: Int, voiceWaitingNumber: Boolean, modeIsBoth: Boolean): List<String> =
    if (voiceWaitingNumber && !modeIsBoth) {
        listOf(VoiceCatalog.CLIP_CHO, n.toString())
    } else {
        listOf(VoiceCatalog.CLIP_CHO)
    }

/**
 * Media3 ExoPlayer implementation over the bundled `asset:///{voiceId}/...`
 * clips. Main-thread only (ExoPlayer requirement) — constructed and used
 * from the UI thread.
 *
 * Audio-focus decision: the clips are ~1s speech cues layered over whatever
 * the table is already listening to, so the player requests NO audio focus
 * (music keeps playing, calls behave normally) but still pauses when audio
 * would become noisy (headphones unplugged).
 */
// PlayerMessage (the jump over trailing silence) is Media3 "unstable" API.
@OptIn(UnstableApi::class)
class ExoVoicePlayer(context: Context) : VoicePlayerApi {

    override var voiceId: String = VoiceCatalog.defaultVoiceId(VoiceCatalog.FALLBACK_VOICES)

    private val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            /* handleAudioFocus = */ false,
        )
        .setHandleAudioBecomingNoisy(true)
        // The default needs WAKE_LOCK, which the manifest removes: nothing
        // plays while the app is in the background.
        .setWakeMode(C.WAKE_MODE_NONE)
        .build()

    /** Clip names behind the player's current media items, in order. */
    private var playlist: List<String> = emptyList()

    /** Pending jump from a number's trailing silence to the event behind it. */
    private var silenceSkip: PlayerMessage? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                // A clip's duration is known only once it is ready.
                if (playbackState == Player.STATE_READY) skipSilenceBeforeEvent()
            }
        })
    }

    override fun speak(clipNames: List<String>) {
        if (clipNames.isEmpty()) return
        // Replacing the playlist stops the in-flight utterance — the native
        // equivalent of voice.js's token cancellation.
        dropSilenceSkip()
        playlist = clipNames
        player.setMediaItems(clipNames.map(::mediaItem))
        player.prepare()
        player.play()
    }

    override fun speakEvent(clipNames: List<String>) {
        if (clipNames.isEmpty()) return
        // A playlist that ended, failed or was paused by unplugged headphones
        // will not advance to a queued clip, so it counts as idle.
        val advancing = player.playWhenReady &&
            (player.playbackState == Player.STATE_BUFFERING ||
                player.playbackState == Player.STATE_READY)
        val events = eventsAfterNumber(
            playlist = playlist,
            playingIndex = if (advancing) player.currentMediaItemIndex else null,
            event = clipNames,
        )
        if (events == null) {
            speak(clipNames)
            return
        }
        if (events == playlist.drop(1)) return
        playlist = playlist.take(1) + events
        player.replaceMediaItems(1, player.mediaItemCount, events.map(::mediaItem))
        skipSilenceBeforeEvent()
    }

    private fun skipSilenceBeforeEvent() {
        val eventWaits = playlist.size > 1 && playlist.first().toIntOrNull() != null
        val duration = player.duration
        if (!eventWaits || player.currentMediaItemIndex != 0 || duration == C.TIME_UNSET) return
        dropSilenceSkip()
        val speechEnd = speechEndMs(duration)
        if (player.currentPosition >= speechEnd) {
            player.seekToNextMediaItem()
            return
        }
        silenceSkip = player
            .createMessage { _, _ ->
                if (player.currentMediaItemIndex == 0) player.seekToNextMediaItem()
            }
            .setPosition(0, speechEnd)
            .setLooper(player.applicationLooper)
            .send()
    }

    private fun dropSilenceSkip() {
        silenceSkip?.cancel()
        silenceSkip = null
    }

    private fun mediaItem(clip: String): MediaItem =
        MediaItem.fromUri("asset:///${VoiceCatalog.clipPath(voiceId, clip)}")

    override fun cancel() {
        dropSilenceSkip()
        playlist = emptyList()
        player.stop()
        player.clearMediaItems()
    }

    override fun release() {
        player.release()
    }
}
