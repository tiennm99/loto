package com.miti99.loto.ui.master

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.EmptyStateHint
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.common.NumberToken
import com.miti99.loto.ui.theme.LotoTheme

/** [dy] is the vertical offset that makes the row a loose pile. */
private class SampleToken(val number: Int, val diameter: Dp, val dy: Dp)

private val TOKENS = listOf(
    SampleToken(7, 56.dp, 10.dp),
    SampleToken(23, 72.dp, (-8).dp),
    SampleToken(45, 88.dp, 4.dp),
    SampleToken(68, 68.dp, (-10).dp),
    SampleToken(90, 60.dp, 12.dp),
)
private val OVERLAP = 8.dp

/** Width of the pile: 344dp of tokens less four overlaps. */
private val PILE_WIDTH = 312.dp

/**
 * Shown to the caller before any round exists.
 *
 * @param onOpenPlayer null hides the way back to the player's card.
 */
@Composable
fun MasterEmptyState(onOpenPlayer: (() -> Unit)?, modifier: Modifier = Modifier) {
    val palette = LotoTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .height(112.dp)
                .clearAndSetSemantics {},
        ) {
            val shrink = minOf(1f, maxWidth / PILE_WIDTH)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(-OVERLAP * shrink),
            ) {
                for (token in TOKENS) {
                    val diameter = token.diameter * shrink
                    NumberToken(
                        text = token.number.toString(),
                        diameter = diameter,
                        digitSize = diameter * 0.58f,
                        ringWidth = diameter * 0.06f,
                        modifier = Modifier.offset(y = token.dy),
                    )
                }
            }
        }
        EmptyStateHint(
            prefix = stringResource(R.string.master_empty_hint_prefix),
            action = stringResource(R.string.master_new_game),
            suffix = stringResource(R.string.master_empty_hint_suffix),
            actionColor = palette.masterHeading,
            fontSize = 18.sp,
        )
        Text(
            text = stringResource(R.string.master_empty_ready),
            color = palette.subtitle,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (onOpenPlayer != null) {
            LotoButton(
                text = stringResource(R.string.master_open_player),
                onClick = onOpenPlayer,
                tone = ButtonTone.OUTLINE,
                modifier = Modifier.padding(top = 32.dp),
            )
        }
    }
}
