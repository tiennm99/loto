package com.miti99.loto.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.miti99.loto.R
import com.miti99.loto.settings.AppMode
import com.miti99.loto.settings.Settings
import com.miti99.loto.state.MasterPanelViewModel
import com.miti99.loto.state.PlayerBoardViewModel
import com.miti99.loto.ui.common.Bunting
import com.miti99.loto.ui.master.CallerBar
import com.miti99.loto.ui.master.MasterPanelScreen
import com.miti99.loto.ui.player.PlayerBoardScreen
import com.miti99.loto.ui.player.WaitingToast
import com.miti99.loto.ui.theme.LotoTheme

/**
 * Page composition, ported from `web/src/routes/+page.svelte`: bunting and
 * header, player board (mode ≠ master), caller panel (mode ≠ player) and
 * footer in one shared scroll, with the caller bar docked under it. Wide
 * windows put the two panels side by side.
 *
 * @param covered a sheet or dialog of the Activity covers the page.
 */
@Composable
fun LotoAppRoot(
    settings: Settings,
    playerViewModel: PlayerBoardViewModel,
    masterViewModel: MasterPanelViewModel,
    covered: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onModeChange: (AppMode) -> Unit,
) {
    val palette = LotoTheme.palette
    val master by masterViewModel.masterState.collectAsState()
    val hostVisible = settings.mode != AppMode.PLAYER
    // Hold the screen awake while numbers are still to be called.
    KeepScreenOn(enabled = shouldKeepScreenOn(settings.mode, master.remaining.size))

    // The host cannot see the numbers behind an overlay, so none are drawn.
    var confirmingNewGame by rememberSaveable { mutableStateOf(false) }
    var confirmingUndo by rememberSaveable { mutableStateOf(false) }
    // The undo question needs a number to ask about, so it is not open
    // without one, whatever a restored flag says.
    val held = covered || confirmingNewGame || (confirmingUndo && master.called.isNotEmpty())
    LaunchedEffect(held) { masterViewModel.setSettingsOpen(held) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(palette.background)) {
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        val layout = WindowLayout.of(
            width = maxWidth,
            height = maxHeight,
            verticalInsets = insets.calculateTopPadding() + insets.calculateBottomPadding(),
        )
        val showDockedBar = hostVisible && master.remaining.isNotEmpty() && !layout.wide
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        ) {
            val scrollState = rememberScrollState()
            val page = remember(scrollState) { PageScroll(scrollState) }
            // The docked bar takes care of the bottom inset while it is there.
            val contentInsets = if (showDockedBar) {
                WindowInsetsSides.Horizontal
            } else {
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .then(page.contentModifier),
            ) {
                Bunting(height = if (layout.roomy) 36.dp else 20.dp)
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(contentInsets))
                        .padding(
                            start = if (layout.roomy) 12.dp else 8.dp,
                            end = if (layout.roomy) 12.dp else 8.dp,
                            top = if (layout.wide) 4.dp else 8.dp,
                            bottom = 16.dp,
                        )
                        .widthIn(
                            max = when {
                                !layout.wide -> 672.dp
                                hostVisible -> 1280.dp
                                else -> 1024.dp
                            },
                        )
                        .fillMaxWidth(),
                ) {
                    PageHeader(layout, onOpenSettings)
                    val player: @Composable (Modifier) -> Unit = { modifier ->
                        PlayerBoardScreen(
                            viewModel = playerViewModel,
                            settings = settings,
                            layout = layout,
                            onOpenCaller = { onModeChange(AppMode.MASTER) },
                            onOpenBoth = { onModeChange(AppMode.BOTH) },
                            modifier = modifier,
                        )
                    }
                    val caller: @Composable (Modifier) -> Unit = { modifier ->
                        MasterPanelScreen(
                            viewModel = masterViewModel,
                            settings = settings,
                            layout = layout,
                            page = page,
                            held = held,
                            confirmingNewGame = confirmingNewGame,
                            onConfirmingNewGameChange = { confirmingNewGame = it },
                            confirmingUndo = confirmingUndo,
                            onConfirmingUndoChange = { confirmingUndo = it },
                            onOpenPlayer = { onModeChange(AppMode.PLAYER) },
                            modifier = modifier,
                        )
                    }
                    when (settings.mode) {
                        AppMode.PLAYER -> player(Modifier)
                        AppMode.MASTER -> caller(Modifier)
                        AppMode.BOTH -> if (layout.wide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(layout.columnGap)) {
                                player(Modifier.weight(1f))
                                caller(Modifier.weight(1f))
                            }
                        } else {
                            player(Modifier)
                            caller(Modifier.padding(top = 40.dp))
                        }
                    }
                    PageFooter(onOpenPrivacy)
                }
            }
            if (showDockedBar) {
                CallerBar(masterViewModel, settings, docked = true, held = held)
            }
        }
        if (settings.mode != AppMode.MASTER) {
            // Over the page title, clear of the card.
            val player by playerViewModel.uiState.collectAsState()
            WaitingToast(
                number = player.waitingNumber,
                reducedMotion = rememberReducedMotion(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun PageHeader(layout: WindowLayout, onOpenSettings: () -> Unit) {
    val palette = LotoTheme.palette
    val titleSize = if (layout.roomy && !layout.landscapePhone) 72.sp else 48.sp
    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                color = palette.title,
                fontSize = titleSize,
                lineHeight = titleSize,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = (-1).sp,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                color = palette.subtitle,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        SettingsButton(onOpenSettings, modifier = Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LotoTheme.palette
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(palette.buttonSecondaryBg)
            .border(1.dp, palette.buttonSecondaryBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.settings_open),
            tint = palette.buttonSecondaryText,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun PageFooter(onOpenPrivacy: () -> Unit) {
    val palette = LotoTheme.palette
    val context = LocalContext.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.footer_inspiration),
            color = palette.subtitle,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            text = stringResource(R.string.footer_credit),
            color = palette.subtitle,
            fontSize = 13.sp,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickable { openInBrowser(context, "https://miti99.com") },
        )
        Text(
            text = stringResource(R.string.footer_privacy),
            color = palette.subtitle,
            fontSize = 13.sp,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onOpenPrivacy)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp)
                .wrapContentHeight(),
        )
    }
}

/** The page is loaded by the browser; the app itself stays offline-only. */
internal fun openInBrowser(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
}
