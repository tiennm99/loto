package com.miti99.loto.ui.player

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.settings.AppMode
import com.miti99.loto.settings.Settings
import com.miti99.loto.state.PlayerBoardViewModel
import com.miti99.loto.state.PlayerUiState
import com.miti99.loto.ui.WindowLayout
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.ConfirmDialog
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.rememberReducedMotion
import com.miti99.loto.ui.toComposeColor

/**
 * The player's side of the page: action buttons, the card (or empty state)
 * and the Kinh dialog. The "Chờ" toast is drawn by the page, over its title.
 */
@Composable
fun PlayerBoardScreen(
    viewModel: PlayerBoardViewModel,
    settings: Settings,
    layout: WindowLayout,
    onOpenCaller: () -> Unit,
    onOpenBoth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val view = LocalView.current
    val reducedMotion = rememberReducedMotion()
    var confirmGenerate by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        RowEventStatus(state)
        ActionButtons(
            hasCard = state.grid != null,
            // While the startup restore is still resolving, `grid` reads null
            // whatever is saved, so an early tap would replace the saved card
            // without asking.
            enabled = !state.loading,
            roomy = layout.roomy,
            // Both ask only when there are marks to lose.
            onNewCard = { if (state.hasMarks) confirmGenerate = true else viewModel.generate() },
            onClear = { if (state.hasMarks) confirmClear = true else viewModel.clearMarks() },
        )

        val grid = state.grid
        val emptyCellColor = settings.emptyCellColor.toComposeColor()
        if (grid != null) {
            PlayerCardGrid(
                grid = grid,
                crossed = state.crossed,
                rowComplete = state.rowComplete,
                waitingCells = state.waitingCells,
                sectionWaiting = state.sectionWaiting,
                emptyCellColor = emptyCellColor,
                textScale = settings.boardTextScale,
                reducedMotion = reducedMotion,
                onCellClick = { row, col ->
                    if (!reducedMotion) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    viewModel.onCellClick(row, col)
                },
                // On large windows, as wide as still lets the card fit the
                // window height. 120dp is the page header and buttons left
                // on screen, 0.68 the card's proportions.
                modifier = Modifier.widthIn(
                    max = maxOf(480.dp, (layout.contentHeight - 120.dp) * 0.68f),
                ),
            )
        } else if (!state.loading) {
            PlayerEmptyState(
                emptyCellColor = emptyCellColor,
                onOpenCaller = onOpenCaller.takeIf { settings.mode == AppMode.PLAYER },
                onOpenBoth = onOpenBoth.takeIf { settings.mode == AppMode.PLAYER },
            )
        }
    }

    if (confirmGenerate) {
        ConfirmDialog(
            title = stringResource(R.string.player_new_card_title),
            body = stringResource(R.string.player_marks_lost),
            confirmLabel = stringResource(R.string.player_new_card_confirm),
            onConfirm = {
                confirmGenerate = false
                viewModel.generate()
            },
            onDismiss = { confirmGenerate = false },
        )
    } else if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.player_clear_title),
            body = stringResource(
                if (settings.mode == AppMode.BOTH) R.string.player_clear_both_body
                else R.string.player_marks_lost,
            ),
            confirmLabel = stringResource(R.string.player_clear_confirm),
            onConfirm = {
                confirmClear = false
                viewModel.clearMarks()
            },
            onDismiss = { confirmClear = false },
        )
    } else if (state.showCongrats) {
        KinhDialog(
            rowNumber = state.congratsRow,
            numbers = state.congratsNumbers,
            uncalled = state.congratsUncalled,
            showConfetti = state.celebrationTier >= 2 && !reducedMotion,
            reducedMotion = reducedMotion,
            onDismiss = { viewModel.dismissCongrats() },
        )
    }
}

/**
 * Tells screen readers about "Chờ" and "Kinh". Always composed, because a
 * live region that appears together with its text is often not announced.
 */
@Composable
private fun RowEventStatus(state: PlayerUiState) {
    val waiting = state.waitingNumber
    val status = when {
        state.showCongrats -> stringResource(R.string.status_kinh, state.completedRows.joinToString(", "))
        waiting != null -> stringResource(R.string.status_waiting, waiting)
        else -> ""
    }
    Box(
        modifier = Modifier
            .size(1.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = status
            },
    )
}

@Composable
private fun ActionButtons(
    hasCard: Boolean,
    enabled: Boolean,
    roomy: Boolean,
    onNewCard: () -> Unit,
    onClear: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        val fontScale = LocalDensity.current.fontScale
        // What both labels, their padding and the gap need.
        val fitsOneRow = !hasCard || maxWidth >= 90.dp + 200.dp * fontScale
        val large = roomy && maxWidth >= 140.dp + 220.dp * fontScale
        val newCard: @Composable (Modifier) -> Unit = { buttonModifier ->
            LotoButton(
                text = stringResource(R.string.player_new_card),
                onClick = onNewCard,
                tone = ButtonTone.ROSE,
                enabled = enabled,
                horizontalPadding = if (large) 32.dp else 16.dp,
                fontSize = if (large) 16.sp else 15.sp,
                modifier = buttonModifier,
            )
        }
        val clear: @Composable (Modifier) -> Unit = { buttonModifier ->
            LotoButton(
                text = stringResource(R.string.player_clear_marks),
                onClick = onClear,
                tone = ButtonTone.OUTLINE,
                enabled = enabled,
                horizontalPadding = if (large) 24.dp else 16.dp,
                fontSize = if (large) 16.sp else 15.sp,
                modifier = buttonModifier,
            )
        }
        if (fitsOneRow) {
            Row(
                horizontalArrangement =
                    Arrangement.spacedBy(if (large) 12.dp else 8.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth(),
            ) {
                newCard(if (large) Modifier else Modifier.weight(1f))
                if (hasCard) clear(Modifier)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                newCard(Modifier.fillMaxWidth())
                clear(Modifier.fillMaxWidth())
            }
        }
    }
}
