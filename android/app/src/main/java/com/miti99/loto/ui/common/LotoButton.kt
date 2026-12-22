package com.miti99.loto.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.ui.theme.LotoTheme

/** Colour role: rose = player and stop, amber = host, sky = draw. Outlines are secondary actions. */
enum class ButtonTone { ROSE, AMBER, SKY, OUTLINE, OUTLINE_AMBER }

/** The app's one button: a flat pill, at least 48dp tall. */
@Composable
fun LotoButton(
    text: String,
    onClick: () -> Unit,
    tone: ButtonTone,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = 20.dp,
    minHeight: Dp = 48.dp,
    fontSize: TextUnit = 16.sp,
) {
    val palette = LotoTheme.palette
    val container = when (tone) {
        ButtonTone.ROSE -> palette.buttonPrimary
        ButtonTone.AMBER -> palette.masterNewGame
        ButtonTone.SKY -> palette.masterDraw
        ButtonTone.OUTLINE -> palette.buttonSecondaryBg
        ButtonTone.OUTLINE_AMBER -> Color.Transparent
    }
    val content = when (tone) {
        ButtonTone.OUTLINE -> palette.buttonSecondaryText
        ButtonTone.OUTLINE_AMBER -> palette.masterHeading
        else -> Color.White
    }
    val border = when (tone) {
        ButtonTone.OUTLINE -> BorderStroke(2.dp, palette.buttonSecondaryBorder)
        ButtonTone.OUTLINE_AMBER -> BorderStroke(2.dp, palette.masterHeading)
        else -> null
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        border = border,
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
        modifier = modifier.heightIn(min = minHeight),
    ) {
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            // A second line for long labels at large system font sizes.
            maxLines = 2,
        )
    }
}
