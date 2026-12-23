package com.miti99.loto.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.EmptyStateHint
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.theme.LotoTheme

/** One section of a valid card: five numbers per row, each in its tens column. */
private val SAMPLE = listOf(
    listOf(3, 0, 21, 0, 45, 0, 67, 0, 82),
    listOf(0, 12, 0, 34, 0, 56, 0, 70, 88),
    listOf(8, 17, 0, 0, 48, 0, 69, 78, 0),
)
private val SLASHED = setOf(34, 69)

/**
 * First screen before a card exists: a sample of the printed card, the hint
 * to create one, and the ways to the caller for whoever runs the game.
 *
 * @param onOpenCaller null hides the caller button.
 * @param onOpenBoth null hides the button for playing and calling on one device.
 */
@Composable
fun PlayerEmptyState(
    emptyCellColor: Color,
    onOpenCaller: (() -> Unit)?,
    onOpenBoth: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = LotoTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp, bottom = 40.dp)
                .widthIn(max = 280.dp)
                .clearAndSetSemantics {},
        ) {
            SampleCard(printed = false, emptyCellColor, Modifier.rotate(4f))
            SampleCard(printed = true, emptyCellColor, Modifier.rotate(-3f))
        }
        EmptyStateHint(
            prefix = stringResource(R.string.player_empty_hint_prefix),
            action = stringResource(R.string.player_new_card),
            suffix = stringResource(R.string.player_empty_hint_suffix),
            actionColor = palette.title,
            fontSize = 16.sp,
        )
        Text(
            text = stringResource(R.string.player_empty_wish),
            color = palette.subtitle,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (onOpenCaller != null) {
            LotoButton(
                text = stringResource(R.string.player_open_caller),
                onClick = onOpenCaller,
                tone = ButtonTone.OUTLINE,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 32.dp),
            )
        }
        if (onOpenBoth != null) {
            LotoButton(
                text = stringResource(R.string.player_open_both),
                onClick = onOpenBoth,
                tone = ButtonTone.OUTLINE,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun SampleCard(printed: Boolean, emptyCellColor: Color, modifier: Modifier) {
    CardFrame(modifier) {
        SectionLabel(
            text = if (printed) stringResource(R.string.section_label_1) else "",
            waiting = false,
            reducedMotion = true,
        )
        for (row in SAMPLE) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (num in row) {
                    if (num == 0) {
                        EmptyCardCell(emptyCellColor, Modifier.weight(1f))
                    } else {
                        NumberCardCell(
                            text = if (printed) num.toString() else "",
                            isCrossed = printed && num in SLASHED,
                            rowComplete = false,
                            waitingAlpha = 0f,
                            digitSize = 18.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
