package com.miti99.loto.ui.master

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.settings.Settings
import com.miti99.loto.state.MasterPanelViewModel
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.common.NumberToken
import com.miti99.loto.ui.rememberReducedMotion
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.theme.gameNumberStyle

/**
 * The one place to draw a number, or to start and stop auto-call; compose it
 * only while a round is live.
 *
 * @param docked true for the bar at the bottom edge of the window, which also
 *   repeats the latest number so the host can stay on the player card; false
 *   inside the caller column, where the hero is right beside it.
 * @param held something covers the page, so auto-call is waiting.
 */
@Composable
fun CallerBar(
    viewModel: MasterPanelViewModel,
    settings: Settings,
    docked: Boolean,
    held: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LotoTheme.palette
    val master by viewModel.masterState.collectAsState()
    val autoRunning by viewModel.autoRunning.collectAsState()
    val armKey by viewModel.armKey.collectAsState()
    val reducedMotion = rememberReducedMotion()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().background(palette.background),
    ) {
        if (docked) HorizontalDivider(thickness = 1.dp, color = palette.boardBorder)
        BoxWithConstraints(
            modifier = if (docked) {
                Modifier
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                        ),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .widthIn(max = 672.dp)
            } else {
                Modifier.padding(vertical = 8.dp)
            },
        ) {
            // The count gives way first when the ring needs the space.
            val showCount = !autoRunning || maxWidth >= 336.dp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (docked) {
                    NumberToken(
                        text = master.called.lastOrNull()?.toString() ?: "–",
                        diameter = 48.dp,
                        // The hero already tells screen readers the number.
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                    if (showCount) {
                        Text(
                            text = "${master.called.size}/90",
                            color = palette.buttonSecondaryText,
                            style = gameNumberStyle(20.dp),
                            maxLines = 1,
                        )
                    }
                }
                if (autoRunning) {
                    AutoCountdown(
                        running = !held,
                        durationSeconds = settings.autoCallSpeed,
                        armKey = armKey,
                        reducedMotion = reducedMotion,
                    )
                }
                DrawButton(
                    autoEnabled = settings.autoCallEnabled,
                    autoRunning = autoRunning,
                    onDraw = viewModel::drawManually,
                    onToggleAuto = viewModel::toggleAuto,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DrawButton(
    autoEnabled: Boolean,
    autoRunning: Boolean,
    onDraw: () -> Unit,
    onToggleAuto: () -> Unit,
    modifier: Modifier,
) {
    LotoButton(
        text = stringResource(
            when {
                !autoEnabled -> R.string.master_draw
                autoRunning -> R.string.master_auto_stop
                else -> R.string.master_auto_start
            },
        ),
        onClick = if (autoEnabled) onToggleAuto else onDraw,
        tone = if (autoRunning) ButtonTone.ROSE else ButtonTone.SKY,
        minHeight = 52.dp,
        fontSize = 20.sp,
        modifier = modifier,
    )
}
