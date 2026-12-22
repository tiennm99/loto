package com.miti99.loto.ui.master

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.ui.common.NumberToken
import com.miti99.loto.ui.theme.CondensedNumberFont
import com.miti99.loto.ui.theme.LotoTheme

/**
 * "Số vừa xổ": the latest number as a large token plus the round's totals.
 * Its height is the same before the first draw, during the round and after
 * the last number, so nothing below it moves.
 *
 * @param number null before the first draw.
 * @param autoSpeed seconds per number; null when auto-call is off.
 * @param drawKey changes on each draw.
 * @param stacked token above the text, for the wide host column.
 */
@Composable
fun CallerHero(
    number: Int?,
    calledCount: Int,
    remainingCount: Int,
    autoSpeed: Int?,
    drawKey: Int,
    diameter: Dp,
    stacked: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val token: @Composable () -> Unit = {
        HeroToken(number, finished = remainingCount == 0, drawKey, diameter, reducedMotion)
    }
    if (stacked) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            token()
            HeroText(calledCount, remainingCount, autoSpeed, Alignment.CenterHorizontally)
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (diameter >= 150.dp) 16.dp else 20.dp),
            modifier = modifier.fillMaxWidth().heightIn(min = diameter),
        ) {
            token()
            HeroText(calledCount, remainingCount, autoSpeed, Alignment.Start)
        }
    }
}

@Composable
private fun HeroToken(
    number: Int?,
    finished: Boolean,
    drawKey: Int,
    diameter: Dp,
    reducedMotion: Boolean,
) {
    val description = listOfNotNull(
        number?.let { stringResource(R.string.master_last_called_number, it) },
        // The draw button is gone after the last number, so say why.
        if (finished) stringResource(R.string.master_done_title) else null,
        if (finished) stringResource(R.string.master_done_body) else null,
    ).joinToString(". ")
    // A round restored from storage or a rotation is not a new draw.
    val firstKey = remember { drawKey }
    // Composed from the start of the round: a live region that appears
    // together with its text is often not announced.
    Box(
        modifier = Modifier.clearAndSetSemantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = description
        },
    ) {
        key(drawKey) {
            val animate = drawKey != firstKey && !reducedMotion
            val drop = remember { Animatable(if (animate) 0f else 1f) }
            LaunchedEffect(Unit) {
                drop.animateTo(1f, tween(DROP_MS, easing = FastOutSlowInEasing))
            }
            NumberToken(
                text = number?.toString() ?: "–",
                diameter = diameter,
                ringWidth = diameter * 0.055f,
                modifier = Modifier.graphicsLayer {
                    val pose = dropPose(drop.value)
                    scaleX = pose.scale
                    scaleY = pose.scale
                    rotationZ = pose.rotation
                },
            )
        }
    }
}

private const val DROP_MS = 350

private class DropPose(val scale: Float, val rotation: Float)

/** One short roll when a new number lands: small and tilted, a little past rest, then at rest. */
private fun dropPose(progress: Float): DropPose {
    val peak = 0.65f
    return if (progress < peak) {
        val t = progress / peak
        DropPose(scale = 0.6f + 0.46f * t, rotation = -14f + 17f * t)
    } else {
        val t = (progress - peak) / (1f - peak)
        DropPose(scale = 1.06f - 0.06f * t, rotation = 3f - 3f * t)
    }
}

@Composable
private fun HeroText(
    calledCount: Int,
    remainingCount: Int,
    autoSpeed: Int?,
    alignment: Alignment.Horizontal,
) {
    val palette = LotoTheme.palette
    Column(horizontalAlignment = alignment) {
        Text(
            text = stringResource(R.string.master_last_called),
            color = palette.subtitle,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clearAndSetSemantics {},
        )
        if (remainingCount == 0) {
            Text(
                text = stringResource(R.string.master_done_title),
                color = palette.masterHeading,
                fontSize = 24.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.master_done_body),
                color = palette.buttonSecondaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Text(
                text = countText(R.string.master_called_label, "$calledCount/90", 28.sp),
                color = palette.foreground,
                fontSize = 24.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = countText(R.string.master_remaining_label, "$remainingCount", 18.sp),
                color = palette.subtitle,
                fontSize = 16.sp,
            )
            if (autoSpeed != null) {
                Text(
                    text = stringResource(R.string.master_auto_speed, autoSpeed),
                    color = palette.subtitle,
                    fontSize = 16.sp,
                )
            }
        }
    }
}

/** "Đã xổ 23/90" with the count in the game-number face. */
@Composable
private fun countText(labelId: Int, count: String, countSize: TextUnit) = buildAnnotatedString {
    append(stringResource(labelId))
    append(" ")
    withStyle(
        SpanStyle(
            fontFamily = CondensedNumberFont,
            fontWeight = FontWeight.Bold,
            fontSize = countSize,
        ),
    ) {
        append(count)
    }
}
