package com.miti99.loto.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.miti99.loto.R
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.theme.gameNumberStyle

/** Cell aspect ratio, taller than wide like the printed card. */
private const val CELL_ASPECT = 3f / 4f

/**
 * One cell of the 9×9 player card. Number cells toggle a diagonal slash
 * (red while the row is in progress, sky blue once the row wins); the cell
 * holding a waiting row's awaited number pulses an amber inset ring.
 */
@Composable
fun PlayerCell(
    num: Int,
    isCrossed: Boolean,
    rowComplete: Boolean,
    isWaiting: Boolean,
    emptyCellColor: Color,
    digitSize: Dp,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (num <= 0) {
        EmptyCardCell(emptyCellColor, modifier)
        return
    }
    val numberDesc = stringResource(R.string.player_cell_number, num)
    val crossedDesc = stringResource(
        if (isCrossed) R.string.player_cell_crossed else R.string.player_cell_not_crossed,
    )
    val waitingDesc = stringResource(R.string.player_cell_waiting_suffix)
    NumberCardCell(
        text = num.toString(),
        isCrossed = isCrossed,
        rowComplete = rowComplete,
        waitingAlpha = if (isWaiting) waitingRingAlpha(reducedMotion) else 0f,
        digitSize = digitSize,
        modifier = modifier
            .toggleable(
                value = isCrossed,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            )
            .semantics {
                contentDescription = numberDesc
                stateDescription = if (isWaiting) crossedDesc + waitingDesc else crossedDesc
            },
    )
}

/** Breathing ring of the awaited cell; a still one with reduced motion. */
@Composable
private fun waitingRingAlpha(reducedMotion: Boolean): Float {
    if (reducedMotion) return 1f
    val transition = rememberInfiniteTransition(label = "cell-waiting")
    val alpha by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cell-waiting-alpha",
    )
    return alpha
}

/** Printed blank, in the colour the user picked. */
@Composable
internal fun EmptyCardCell(color: Color, modifier: Modifier = Modifier) {
    val palette = LotoTheme.palette
    Box(
        modifier = modifier
            .aspectRatio(CELL_ASPECT)
            .background(color)
            .background(palette.emptyCellDim)
            .border(1.dp, palette.cellBorder),
    )
}

/**
 * Look of a number cell, without behaviour. The digits carry no semantics:
 * the caller describes the whole cell.
 */
@Composable
internal fun NumberCardCell(
    text: String,
    isCrossed: Boolean,
    rowComplete: Boolean,
    /** 0 = not the awaited cell. */
    waitingAlpha: Float,
    digitSize: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = LotoTheme.palette
    val won = isCrossed && rowComplete
    val background = when {
        won -> palette.cellWinBg
        isCrossed -> palette.cellCrossedBg
        waitingAlpha > 0f -> palette.waitingBg
        else -> palette.cellBg
    }
    val textColor = when {
        won -> palette.cellWinText
        isCrossed -> palette.cellCrossedText
        else -> palette.cellText
    }
    val slashColor = if (won) palette.crossWinStroke else palette.crossStroke
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(CELL_ASPECT)
            .background(background)
            .border(1.dp, palette.cellBorder)
            .drawBehind {
                if (waitingAlpha > 0f) {
                    // Wholly inside the cell, so neighbours never cover it.
                    val width = 3.dp.toPx()
                    drawRect(
                        color = palette.waitingRing.copy(alpha = waitingAlpha),
                        topLeft = Offset(width / 2, width / 2),
                        size = Size(size.width - width, size.height - width),
                        style = Stroke(width),
                    )
                }
            },
    ) {
        Text(
            text = text,
            color = textColor,
            style = gameNumberStyle(digitSize),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
        if (isCrossed) {
            // On top of the digits, bottom left to top right.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val inset = 7.dp.toPx()
                        drawLine(
                            color = slashColor,
                            start = Offset(inset, size.height - inset),
                            end = Offset(size.width - inset, inset),
                            strokeWidth = 3.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    },
            )
        }
    }
}
