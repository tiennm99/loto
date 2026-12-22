package com.miti99.loto.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import com.miti99.loto.ui.theme.LotoTheme
import kotlin.math.ceil

// One swag of the string is drawn in a 100 x 30 box and repeated.
private const val SWAG_WIDTH = 100f
private const val SWAG_HEIGHT = 30f

/** Left edge of each pennant and the sag of the string there. */
private val PENNANTS = listOf(3f to 5f, 28f to 9f, 53f to 9f, 78f to 5f)

/**
 * Cờ dây: the string of pennants over a fair stall, ported from
 * `Bunting.svelte`. Decorative, flat and static.
 */
@Composable
fun Bunting(height: Dp, modifier: Modifier = Modifier) {
    val palette = LotoTheme.palette
    val string = remember {
        Path().apply {
            moveTo(0f, 2f)
            quadraticTo(50f, 16f, 100f, 2f)
        }
    }
    val pennants = remember {
        PENNANTS.map { (x, y) ->
            Path().apply {
                moveTo(x, y)
                relativeLineTo(19f, 0f)
                relativeLineTo(-9.5f, 18f)
                close()
            }
        }
    }
    val fills = listOf(
        palette.buntingRose,
        palette.buntingAmber,
        palette.buntingSky,
        palette.buntingPlain,
    )
    Canvas(modifier = modifier.fillMaxWidth().height(height).clipToBounds()) {
        val factor = size.height / SWAG_HEIGHT
        val swagWidth = SWAG_WIDTH * factor
        val count = ceil(size.width / swagWidth).toInt() + 1
        val left = (size.width - count * swagWidth) / 2
        for (i in 0 until count) {
            translate(left = left + i * swagWidth) {
                scale(factor, pivot = Offset.Zero) {
                    drawPath(string, palette.buntingString, style = Stroke(1.5f))
                    pennants.forEachIndexed { p, path -> drawPath(path, fills[p]) }
                    drawPath(pennants.last(), palette.buntingPlainBorder, style = Stroke(1f))
                }
            }
        }
    }
}
