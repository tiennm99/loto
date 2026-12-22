package com.miti99.loto.ui.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miti99.loto.R
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.common.NumberToken
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.theme.gameNumberStyle

/**
 * "Kinh!" dialog: shows the completed row's five numbers large enough to
 * read out to the caller, who checks them against the called numbers.
 *
 * The content fills the window, so the dialog never sees a tap outside it;
 * a backdrop behind the card closes it instead. Confetti is drawn inside this window
 * too: anything in the page behind would be under the scrim.
 *
 * @param uncalled the numbers of the row the caller has not drawn; null when
 *   this device is not the caller and cannot know.
 */
@Composable
fun KinhDialog(
    rowNumber: Int,
    numbers: List<Int>,
    uncalled: List<Int>?,
    showConfetti: Boolean,
    reducedMotion: Boolean,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val currentOnDismiss by rememberUpdatedState(onDismiss)
        Box(modifier = Modifier.fillMaxSize()) {
            // Without semantics: screen readers use the button or go back.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } },
            )
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            ) {
                val compact = maxHeight < 480.dp
                Box(
                    modifier = Modifier
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (compact) 16.dp else 48.dp,
                            bottom = 16.dp,
                        )
                        .widthIn(max = 384.dp)
                        // Taps on the card must not reach the backdrop.
                        .pointerInput(Unit) { detectTapGestures {} },
                ) {
                    KinhCard(rowNumber, numbers, uncalled, compact, onDismiss)
                    KinhEmoji(reducedMotion, showPopper = !compact)
                }
            }
            if (showConfetti) ConfettiOverlay()
        }
    }
}

@Composable
private fun KinhCard(
    rowNumber: Int,
    numbers: List<Int>,
    uncalled: List<Int>?,
    compact: Boolean,
    onDismiss: () -> Unit,
) {
    val palette = LotoTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.dialogBg, RoundedCornerShape(24.dp))
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = if (compact) 12.dp else 32.dp,
                bottom = if (compact) 16.dp else 24.dp,
            ),
    ) {
        // Only the texts scroll, so the button is on screen at any height.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.kinh_title),
                color = palette.kinhTitle,
                fontSize = 56.sp,
                lineHeight = 64.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.kinh_row, rowNumber),
                color = palette.foreground,
                fontSize = 20.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 16.dp),
            ) {
                for (num in numbers) {
                    if (uncalled?.contains(num) == true) UncalledToken(num)
                    else NumberToken(num.toString(), diameter = 40.dp)
                }
            }
            Text(
                text = stringResource(R.string.kinh_read_out),
                color = palette.dialogText,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (uncalled != null) {
                Text(
                    text = if (uncalled.isEmpty()) {
                        stringResource(R.string.kinh_all_called)
                    } else {
                        stringResource(R.string.kinh_uncalled, uncalled.joinToString(", "))
                    },
                    color = if (uncalled.isEmpty()) palette.kinhAllCalled else palette.kinhUncalled,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Text(
                text = stringResource(R.string.kinh_shout),
                color = palette.subtitle,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        LotoButton(
            text = stringResource(R.string.kinh_dismiss),
            onClick = onDismiss,
            tone = ButtonTone.ROSE,
            horizontalPadding = 32.dp,
            modifier = Modifier.padding(top = if (compact) 12.dp else 20.dp),
        )
    }
}

/** A number the caller has not drawn: no solid disc, like on the host board. */
@Composable
private fun UncalledToken(num: Int) {
    val color = LotoTheme.palette.kinhUncalled
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .drawBehind {
                val width = 3.dp.toPx()
                drawCircle(
                    color = color,
                    radius = (size.minDimension - width) / 2,
                    center = Offset(size.width / 2, size.height / 2),
                    style = Stroke(
                        width = width,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                        ),
                    ),
                )
            },
    ) {
        Text(text = num.toString(), color = color, style = gameNumberStyle(24.dp), maxLines = 1)
    }
}

/** Decorative 🎉 over the top edge and ✨ 🎊 in the corners. */
@Composable
private fun BoxScope.KinhEmoji(reducedMotion: Boolean, showPopper: Boolean) {
    val bounce: Float
    val spin: Float
    if (reducedMotion) {
        bounce = 0f
        spin = 0f
    } else {
        val transition = rememberInfiniteTransition(label = "kinh-emoji")
        val animatedBounce by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kinh-bounce",
        )
        val animatedSpin by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
            label = "kinh-spin",
        )
        bounce = animatedBounce
        spin = animatedSpin
    }
    if (showPopper) {
        Text(
            text = "🎉",
            fontSize = 48.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-36).dp)
                .graphicsLayer { translationY = -bounce * 12.dp.toPx() }
                .clearAndSetSemantics {},
        )
    }
    Text(
        text = "✨",
        fontSize = 24.sp,
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = 20.dp, top = 16.dp)
            .graphicsLayer { rotationZ = spin }
            .clearAndSetSemantics {},
    )
    Text(
        text = "🎊",
        fontSize = 24.sp,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 20.dp, top = 16.dp)
            .graphicsLayer { rotationZ = -spin }
            .clearAndSetSemantics {},
    )
}
