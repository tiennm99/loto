package com.miti99.loto.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.theme.gameNumberStyle

/**
 * Con lô tô: a solid wooden disc with a painted ring. Used for every called
 * number: hero, recent draws, host board, Kinh dialog.
 */
@Composable
fun NumberToken(
    text: String,
    diameter: Dp,
    modifier: Modifier = Modifier,
    digitSize: Dp = diameter * 0.6f,
    ringWidth: Dp = 3.dp,
) {
    val palette = LotoTheme.palette
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(diameter)
            .background(palette.tokenBg, CircleShape)
            .border(ringWidth, palette.tokenBorder, CircleShape),
    ) {
        Text(
            text = text,
            color = palette.tokenText,
            style = gameNumberStyle(digitSize),
            maxLines = 1,
            softWrap = false,
        )
    }
}
