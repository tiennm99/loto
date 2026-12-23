package com.miti99.loto.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp

/** Hội-chợ flavour set (lantern, bamboo, chopsticks), so it reads as a Vietnamese fair. */
private val CONFETTI_EMOJI = listOf("🎊", "✨", "🎉", "🥳", "🥢", "🎋", "🏮")
private val PIECES = List(12, ConfettiPiece::of)
private val TOTAL_MS = PIECES.maxOf { it.delayMs + it.durationMs }

/**
 * Falling-emoji burst for tier-2 celebrations, the native counterpart of the
 * web's `.confetti` keyframes. One shared clock drives all pieces — no
 * per-piece animators.
 */
@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(
            targetValue = 1f,
            animationSpec = tween(TOTAL_MS, easing = LinearEasing),
        )
    }
    Box(modifier = modifier.fillMaxSize().onSizeChanged { size = it }.clearAndSetSemantics {}) {
        val elapsed = clock.value * TOTAL_MS
        PIECES.forEachIndexed { i, piece ->
            val t = ((elapsed - piece.delayMs) / piece.durationMs).coerceIn(0f, 1f)
            if (t <= 0f) return@forEachIndexed
            Text(
                text = CONFETTI_EMOJI[i % CONFETTI_EMOJI.size],
                fontSize = piece.sizeSp.sp,
                modifier = Modifier.graphicsLayer {
                    translationX = (piece.x + piece.drift * t) * size.width
                    translationY = (-0.1f + 1.2f * t) * size.height
                    rotationZ = piece.rotation * t
                    alpha = when {
                        t < 0.1f -> t / 0.1f
                        else -> 0.85f
                    }
                },
            )
        }
    }
}
