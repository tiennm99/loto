package com.miti99.loto.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.theme.gameNumberStyle

/**
 * "Chờ N" pill. It takes no touches, so it never blocks what is under it,
 * and has no semantics: the player board's live region carries the text.
 *
 * @param number the awaited number; null hides the pill.
 */
@Composable
fun WaitingToast(number: Int?, reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val palette = LotoTheme.palette
    // Kept while the pill fades out.
    var shown by remember { mutableIntStateOf(0) }
    if (number != null && number != shown) shown = number
    AnimatedVisibility(
        visible = number != null,
        enter = EnterTransition.None,
        exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(400)),
        modifier = modifier.clearAndSetSemantics {},
    ) {
        // A new number pops in again, even while the previous one is showing.
        key(shown) {
            val pop = remember { Animatable(if (reducedMotion) 1f else 0.8f) }
            LaunchedEffect(Unit) {
                pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
                    .shadow(6.dp, CircleShape)
                    .background(palette.toastBg, CircleShape)
                    .padding(horizontal = 24.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.toast_waiting),
                    color = palette.toastText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = shown.toString(),
                    color = palette.toastText,
                    style = gameNumberStyle(32.dp),
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
    }
}
