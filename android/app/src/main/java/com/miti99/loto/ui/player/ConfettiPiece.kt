package com.miti99.loto.ui.player

/**
 * How one confetti piece falls. Everything derives from the index, so a burst
 * looks the same every time and needs no random state.
 */
class ConfettiPiece(
    /** Start position as a fraction of the width. */
    val x: Float,
    /** Sideways travel over the whole fall, as a fraction of the width. */
    val drift: Float,
    val delayMs: Int,
    val durationMs: Int,
    /** Degrees turned over the whole fall. */
    val rotation: Float,
    val sizeSp: Float,
) {
    companion object {
        /**
         * Each property steps by a different irrational fraction. That keeps
         * neighbouring pieces apart, and the properties unrelated to each
         * other; a shared step would line the pieces up on a diagonal.
         */
        fun of(index: Int): ConfettiPiece = ConfettiPiece(
            x = 0.02f + 0.88f * spread(index, 0.618034f),
            drift = -0.12f + 0.24f * spread(index, 0.754878f),
            delayMs = (700 * spread(index, 0.414214f)).toInt(),
            durationMs = 1400 + (1000 * spread(index, 0.732051f)).toInt(),
            rotation = -360f + 720f * spread(index, 0.236068f),
            sizeSp = 24f + 16f * spread(index, 0.302776f),
        )

        /** In 0..1, evenly spread over consecutive indices. */
        private fun spread(index: Int, step: Float): Float = (index * step + 0.5f) % 1f
    }
}
