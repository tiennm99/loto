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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.game.PlayerCard
import com.miti99.loto.ui.theme.LotoTheme

private val sectionLabelIds =
    listOf(R.string.section_label_1, R.string.section_label_2, R.string.section_label_3)

/**
 * The printed Tân Tân card: three stacked 3×9 sections, each headed by a
 * label band, in one solid frame. A waiting section's band pulses an amber
 * ring.
 */
@Composable
fun PlayerCardGrid(
    grid: List<List<Int>>,
    crossed: List<List<Boolean>>,
    rowComplete: List<Boolean>,
    waitingCells: Set<PlayerCard.Cell>,
    sectionWaiting: List<Boolean>,
    emptyCellColor: Color,
    textScale: Float,
    reducedMotion: Boolean,
    onCellClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val digitSize = cardDigitSize(cardWidth = maxWidth, textScale = textScale)
        CardFrame {
            for ((sectionIdx, startRow) in listOf(0, 3, 6).withIndex()) {
                SectionLabel(
                    text = stringResource(sectionLabelIds[sectionIdx]),
                    waiting = sectionWaiting.getOrNull(sectionIdx) == true,
                    reducedMotion = reducedMotion,
                )
                for (row in startRow until startRow + 3) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 9) {
                            PlayerCell(
                                num = grid[row][col],
                                isCrossed = crossed.getOrNull(row)?.getOrNull(col) == true,
                                rowComplete = rowComplete.getOrNull(row) == true,
                                isWaiting = waitingCells.contains(PlayerCard.Cell(row, col)),
                                emptyCellColor = emptyCellColor,
                                digitSize = digitSize,
                                reducedMotion = reducedMotion,
                                onClick = { onCellClick(row, col) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Digits follow the card's width, scaled by the "Cỡ chữ bảng" setting. The
 * cap keeps two digits inside a cell, which is a ninth of the card.
 */
internal fun cardDigitSize(cardWidth: Dp, textScale: Float): Dp =
    minOf(maxOf(22.dp, cardWidth * 0.06f) * textScale, cardWidth * 0.09f)

/** One solid bar on all four sides of a printed card. */
@Composable
internal fun CardFrame(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val palette = LotoTheme.palette
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.sectionAccent)
            .padding(4.dp)
            .background(palette.background),
        content = content,
    )
}

@Composable
internal fun SectionLabel(text: String, waiting: Boolean, reducedMotion: Boolean) {
    val palette = LotoTheme.palette
    // Waiting ring: inset amber ring breathing at 2.4s; static when reduced.
    val ringAlpha: Float = if (waiting && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "section-waiting")
        val alpha by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "section-waiting-alpha",
        )
        alpha
    } else if (waiting) {
        0.6f
    } else {
        0f
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.sectionBandBg)
            .then(
                if (waiting) {
                    Modifier.border(2.dp, palette.sectionWaitingRing.copy(alpha = ringAlpha))
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        LabelRule(Modifier.weight(1f))
        Text(
            text = text.uppercase(),
            color = palette.sectionAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            letterSpacing = 0.14.em,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        LabelRule(Modifier.weight(1f))
    }
}

@Composable
private fun LabelRule(modifier: Modifier) {
    Box(
        modifier = modifier
            .height(2.dp)
            .background(LotoTheme.palette.sectionAccent.copy(alpha = 0.7f)),
    )
}
