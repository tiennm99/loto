package com.miti99.loto.ui.master

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.settings.AppMode
import com.miti99.loto.settings.Settings
import com.miti99.loto.state.MasterPanelViewModel
import com.miti99.loto.ui.PageScroll
import com.miti99.loto.ui.WindowLayout
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.ConfirmDialog
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.rememberReducedMotion
import com.miti99.loto.ui.rememberStickyArea
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.toComposeColor

/**
 * The host (quản trò) surface: heading, latest number, recent draws and the
 * 11×9 tracking board (or the empty state). On narrow windows the page docks
 * [CallerBar] to the bottom edge; on wide ones it is composed here, stuck to
 * the top of the caller column.
 *
 * @param confirmingNewGame owned by the page, which holds auto-call back
 *   while the question is open. So is [confirmingUndo].
 * @param held something covers the page, so auto-call is waiting.
 */
@Composable
fun MasterPanelScreen(
    viewModel: MasterPanelViewModel,
    settings: Settings,
    layout: WindowLayout,
    page: PageScroll,
    held: Boolean,
    confirmingNewGame: Boolean,
    onConfirmingNewGameChange: (Boolean) -> Unit,
    confirmingUndo: Boolean,
    onConfirmingUndoChange: (Boolean) -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val master by viewModel.masterState.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val tickKey by viewModel.tickKey.collectAsState()
    val reducedMotion = rememberReducedMotion()

    val isLive = master.remaining.isNotEmpty()
    val hasGame = isLive || master.called.isNotEmpty()
    // Two columns of its own. In both mode the page already puts this panel
    // in a column, so it keeps the stacked layout there.
    val split = settings.mode == AppMode.MASTER && hasGame && layout.wide
    val sticky = rememberStickyArea(page)
    val heroRequester = remember { BringIntoViewRequester() }

    // Host-only mode: bring the hero back on each draw; nothing moves when it
    // is already visible. In both mode the page never scrolls on a draw,
    // because the host may be marking their own card and the caller bar shows
    // the number. The split layout keeps the hero on screen by itself.
    val firstTickKey = remember { tickKey }
    val scrollOnDraw = settings.mode == AppMode.MASTER && !split
    LaunchedEffect(tickKey) {
        if (scrollOnDraw && tickKey != firstTickKey) heroRequester.bringIntoView()
    }

    val heading: @Composable () -> Unit = {
        PanelHeading(
            isLive = isLive,
            // While the startup restore is still resolving, a saved round
            // reads as "no game", so an early tap would replace it unasked.
            enabled = !loading,
            onNewGame = {
                if (master.called.isNotEmpty()) onConfirmingNewGameChange(true)
                else viewModel.newGame()
            },
        )
    }
    val hero: @Composable (Dp, Boolean) -> Unit = { diameter, stacked ->
        CallerHero(
            number = master.called.lastOrNull(),
            calledCount = master.called.size,
            remainingCount = master.remaining.size,
            autoSpeed = settings.autoCallSpeed.takeIf { settings.autoCallEnabled },
            drawKey = tickKey,
            diameter = diameter,
            stacked = stacked,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .padding(top = if (layout.wide) 8.dp else 0.dp, bottom = 16.dp)
                .bringIntoViewRequester(heroRequester),
        )
        RecentDraws(
            called = master.called,
            onUndo = { onConfirmingUndoChange(true) },
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
    val board: @Composable (Modifier) -> Unit = { boardModifier ->
        Column(modifier = boardModifier.fillMaxWidth()) {
            CallerBoard(
                called = master.called,
                emptyCellColor = settings.emptyCellColor.toComposeColor(),
                textScale = settings.boardTextScale,
            )
            if (master.called.isNotEmpty()) {
                CallerHistory(master.called, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }

    if (split) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val controlsWidth = maxOf(300.dp, (maxWidth - layout.columnGap) * 5 / 12)
            Row(
                horizontalArrangement = Arrangement.spacedBy(layout.columnGap),
                modifier = sticky.containerModifier.fillMaxWidth(),
            ) {
                Column(modifier = sticky.itemModifier.width(controlsWidth)) {
                    heading()
                    if (isLive) CallerBar(viewModel, settings, docked = false, held = held)
                    hero(splitHeroDiameter(layout, controlsWidth), !layout.landscapePhone)
                }
                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f)) {
                    // Whole board on screen: 180dp is the page header plus a
                    // small margin, 9/11 the board's proportions. A landscape
                    // phone is too short for that, so the board fills its
                    // column and the page scrolls.
                    board(
                        if (layout.landscapePhone) Modifier
                        else Modifier.widthIn(
                            max = maxOf(480.dp, (layout.contentHeight - 180.dp) * 9 / 11),
                        ),
                    )
                }
            }
        }
    } else {
        Column(modifier = modifier.then(sticky.containerModifier).fillMaxWidth()) {
            heading()
            if (isLive && layout.wide) {
                CallerBar(
                    viewModel,
                    settings,
                    docked = false,
                    held = held,
                    modifier = sticky.itemModifier,
                )
            }
            if (hasGame) {
                hero(if (layout.roomy && !layout.landscapePhone) 144.dp else 112.dp, false)
                board(Modifier)
            } else if (!loading) {
                MasterEmptyState(
                    onOpenPlayer = onOpenPlayer.takeIf { settings.mode == AppMode.MASTER },
                )
            }
        }
    }

    if (confirmingNewGame) {
        ConfirmDialog(
            title = stringResource(R.string.master_new_game_title),
            body = stringResource(R.string.master_new_game_body, master.called.size),
            confirmLabel = stringResource(R.string.master_new_game),
            cancelLabel = stringResource(
                if (isLive) R.string.master_keep_playing else R.string.dialog_cancel,
            ),
            confirmTone = ButtonTone.AMBER,
            onConfirm = {
                onConfirmingNewGameChange(false)
                viewModel.newGame()
            },
            onDismiss = { onConfirmingNewGameChange(false) },
        )
    }

    val last = master.called.lastOrNull()
    if (confirmingUndo && last != null) {
        ConfirmDialog(
            title = stringResource(R.string.master_undo_title, last),
            body = stringResource(R.string.master_undo_body),
            confirmLabel = stringResource(R.string.master_undo_confirm),
            confirmTone = ButtonTone.AMBER,
            onConfirm = {
                onConfirmingUndoChange(false)
                viewModel.undoLast(last)
            },
            onDismiss = { onConfirmingUndoChange(false) },
        )
    }
}

/** Hero token in the two-column layout; the height term keeps the recent draws on screen. */
private fun splitHeroDiameter(layout: WindowLayout, controlsWidth: Dp): Dp =
    if (layout.landscapePhone) {
        // Beside its text, which needs the other half.
        minOf(160.dp, controlsWidth / 2)
    } else {
        minOf(layout.width * 0.24f, layout.contentHeight - 480.dp).coerceIn(160.dp, 440.dp)
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelHeading(isLive: Boolean, enabled: Boolean, onNewGame: () -> Unit) {
    // Wraps instead of clipping at large font scales.
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.master_heading).uppercase(),
            color = LotoTheme.palette.masterHeading,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
            modifier = Modifier.semantics { heading() },
        )
        LotoButton(
            text = stringResource(R.string.master_new_game),
            onClick = onNewGame,
            // Ends the round while one is live, so it steps back then.
            tone = if (isLive) ButtonTone.OUTLINE_AMBER else ButtonTone.AMBER,
            enabled = enabled,
        )
    }
}
