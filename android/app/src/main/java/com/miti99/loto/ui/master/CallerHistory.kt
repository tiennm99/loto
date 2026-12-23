package com.miti99.loto.ui.master

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.common.NumberToken
import com.miti99.loto.ui.theme.LotoTheme

private val TOKEN = 36.dp
private val GAP = 6.dp

/**
 * The draws before the latest one, newest first, on one line that never
 * wraps, and the button that takes back the latest one. Keeps its height
 * when empty, so the board under it stays put.
 */
@Composable
fun RecentDraws(called: List<Int>, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    // Side by side, the button takes the room of the tokens at large font scales.
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            RecentTokens(called)
            UndoButton(shown = called.isNotEmpty(), onUndo)
        }
    } else {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            RecentTokens(called, Modifier.weight(1f))
            UndoButton(shown = called.isNotEmpty(), onUndo)
        }
    }
}

/** Takes its space even while hidden, so the first draw moves nothing. */
@Composable
private fun UndoButton(shown: Boolean, onUndo: () -> Unit) {
    LotoButton(
        text = stringResource(R.string.master_undo),
        onClick = onUndo,
        tone = ButtonTone.OUTLINE,
        enabled = shown,
        horizontalPadding = 16.dp,
        fontSize = 15.sp,
        modifier = if (shown) Modifier else Modifier.alpha(0f).clearAndSetSemantics {},
    )
}

@Composable
private fun RecentTokens(called: List<Int>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.master_recent),
            color = LotoTheme.palette.subtitle,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(TOKEN)) {
            val fitting = ((maxWidth + GAP) / (TOKEN + GAP)).toInt()
            Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                for (num in called.dropLast(1).takeLast(fitting).asReversed()) {
                    DrawToken(num)
                }
            }
        }
    }
}

/**
 * Every drawn number in draw order, behind a toggle. Goes below the board,
 * because it grows with each draw.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallerHistory(called: List<Int>, modifier: Modifier = Modifier) {
    val palette = LotoTheme.palette
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button) { open = !open }
                // Read out as "expanded" / "collapsed".
                .semantics {
                    if (open) {
                        collapse {
                            open = false
                            true
                        }
                    } else {
                        expand {
                            open = true
                            true
                        }
                    }
                }
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.master_call_order),
                color = palette.buttonSecondaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.master_call_order_count, called.size),
                color = palette.buttonSecondaryText,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.buttonSecondaryText,
                modifier = Modifier.size(24.dp).rotate(if (open) 180f else 0f),
            )
        }
        if (open) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(GAP),
                verticalArrangement = Arrangement.spacedBy(GAP),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
            ) {
                for (num in called) DrawToken(num)
            }
        }
    }
}

@Composable
private fun DrawToken(num: Int) {
    NumberToken(num.toString(), diameter = TOKEN, digitSize = 20.dp, ringWidth = 2.dp)
}
