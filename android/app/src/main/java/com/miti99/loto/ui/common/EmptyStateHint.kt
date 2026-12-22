package com.miti99.loto.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import com.miti99.loto.ui.theme.LotoTheme

/** "Nhấn "<action>" để ...", with the button's name in the button's colour. */
@Composable
fun EmptyStateHint(
    prefix: String,
    action: String,
    suffix: String,
    actionColor: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = buildAnnotatedString {
            append("$prefix ")
            withStyle(SpanStyle(color = actionColor, fontWeight = FontWeight.Bold)) {
                append("\"$action\"")
            }
            append(" $suffix")
        },
        color = LotoTheme.palette.subtitle,
        fontSize = fontSize,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}
