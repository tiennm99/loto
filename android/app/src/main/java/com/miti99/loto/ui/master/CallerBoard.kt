package com.miti99.loto.ui.master

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.miti99.loto.R
import com.miti99.loto.ui.common.NumberToken
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.theme.gameNumberStyle

/** The host's 11×9 tracking board: which numbers are out, and in what order. */
@Composable
fun CallerBoard(
    called: List<Int>,
    emptyCellColor: Color,
    textScale: Float,
    modifier: Modifier = Modifier,
) {
    val palette = LotoTheme.palette
    // number -> 1-based draw order, for checking a Kinh.
    val callOrder = remember(called) { called.withIndex().associate { (i, n) -> n to i + 1 } }
    val lastCalled = called.lastOrNull()
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val sizes = BoardSizes.of(cell = maxWidth / MasterBoardLayout.COLS, textScale = textScale)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.boardBg)
                .border(1.dp, palette.boardBorder, shape),
        ) {
            for (row in MasterBoardLayout.BOARD) {
                // The ring of the latest number may reach over its
                // neighbours, so its row and cell are drawn last.
                val hasLast = lastCalled != null && lastCalled in row
                Row(modifier = Modifier.fillMaxWidth().zIndex(if (hasLast) 1f else 0f)) {
                    for (num in row) {
                        if (num == 0) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(emptyCellColor)
                                    .border(0.5.dp, palette.boardCellBorder),
                            )
                        } else {
                            val isLast = num == lastCalled
                            BoardCell(
                                num = num,
                                order = callOrder[num],
                                isLast = isLast,
                                sizes = sizes,
                                modifier = Modifier.weight(1f).zIndex(if (isLast) 1f else 0f),
                            )
                        }
                    }
                }
            }
        }
    }
}

internal data class BoardSizes(val token: Dp, val digits: Dp, val order: Dp) {
    companion object {
        fun of(cell: Dp, textScale: Float) = BoardSizes(
            // Larger digits need a larger disc, or the cap on the digits
            // would make "Lớn" and "Rất lớn" look the same.
            token = cell * if (textScale > 1f) 0.92f else 0.82f,
            digits = minOf(cell * 0.53f * textScale, cell * 0.6f),
            order = maxOf(cell * 0.24f, 10.dp),
        )
    }
}

@Composable
private fun BoardCell(
    num: Int,
    /** 1-based draw order; null = not called. */
    order: Int?,
    isLast: Boolean,
    sizes: BoardSizes,
    modifier: Modifier,
) {
    val palette = LotoTheme.palette
    val description = if (order != null) {
        stringResource(R.string.master_cell_called, num, order)
    } else {
        stringResource(R.string.master_cell_uncalled, num)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .background(palette.boardBg)
            .border(0.5.dp, palette.boardCellBorder)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        if (order == null) {
            Text(
                text = num.toString(),
                color = palette.uncalledText,
                style = gameNumberStyle(sizes.digits),
                maxLines = 1,
                softWrap = false,
            )
        } else {
            if (isLast) {
                Box(
                    modifier = Modifier
                        .requiredSize(sizes.token + 6.dp)
                        .background(palette.lastCalledRing, CircleShape),
                )
            }
            NumberToken(num.toString(), diameter = sizes.token, digitSize = sizes.digits)
            Text(
                text = order.toString(),
                color = palette.subtitle,
                style = gameNumberStyle(sizes.order),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(0.5.dp)
                    .background(palette.boardBg, RoundedCornerShape(bottomStart = 6.dp, topEnd = 2.dp))
                    .padding(horizontal = 2.dp),
            )
        }
    }
}
