package com.miti99.loto

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.miti99.loto.state.LotoViewModelFactory
import com.miti99.loto.state.MasterPanelViewModel
import com.miti99.loto.state.PlayerBoardViewModel
import com.miti99.loto.state.SettingsViewModel
import com.miti99.loto.ui.LotoAppRoot
import com.miti99.loto.ui.PrivacyDialog
import com.miti99.loto.ui.common.ConfirmDialog
import com.miti99.loto.ui.settings.SettingsSheet
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.theme.isDark

class MainActivity : ComponentActivity() {

    private val factory by lazy { LotoViewModelFactory(application as LotoApplication) }
    private val playerViewModel: PlayerBoardViewModel by viewModels { factory }
    private val masterViewModel: MasterPanelViewModel by viewModels { factory }
    private val settingsViewModel: SettingsViewModel by viewModels { factory }

    override fun onStart() {
        super.onStart()
        masterViewModel.setForeground(true)
    }

    override fun onStop() {
        super.onStop()
        // Pause auto-call while backgrounded — numbers nobody hears must not
        // drain the deck (the web's hidden tab was throttled for free).
        masterViewModel.setForeground(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        // L1: release the app-scoped ExoPlayer only on an explicit, final
        // exit (the "Thoát" confirm below calls finish()), not on a
        // recreate (rotation/config change also calls onDestroy without
        // isFinishing). finish() does not guarantee the process dies —
        // Android can relaunch into the same cached process/Application
        // instance — so LotoApplication.releaseVoicePlayer() (H1) drops the
        // reference rather than leaving a terminal `by lazy` player behind;
        // the next voicePlayer access rebuilds a working one.
        if (isFinishing) {
            (application as LotoApplication).releaseVoicePlayer()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // First frame only; follows the in-app theme once composed.
        enableEdgeToEdge()
        val app = application as LotoApplication
        // The first composed frame should already have the saved theme, mode,
        // card and round. Capped, so slow storage cannot look like a hang.
        val splashDeadline = SystemClock.uptimeMillis() + MAX_SPLASH_MS
        splash.setKeepOnScreenCondition {
            SystemClock.uptimeMillis() < splashDeadline && (
                app.settingsOrNull.value == null ||
                    playerViewModel.uiState.value.loading ||
                    masterViewModel.loading.value
                )
        }
        setContent {
            val settings by app.settingsState.collectAsState()
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showPrivacy by rememberSaveable { mutableStateOf(false) }
            var showExitConfirm by rememberSaveable { mutableStateOf(false) }
            val dark = settings.theme.isDark()
            // The in-app theme can differ from the system one, and the bar
            // icons have to contrast with the page.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle =
                        SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle =
                        SystemBarStyle.auto(LIGHT_NAV_SCRIM, DARK_NAV_SCRIM) { dark },
                )
                onDispose {}
            }
            LotoTheme(dark = dark) {
                // Compose dialogs and the settings sheet consume back in
                // their own windows; this fires only at the root.
                BackHandler { showExitConfirm = true }
                LotoAppRoot(
                    settings = settings,
                    playerViewModel = playerViewModel,
                    masterViewModel = masterViewModel,
                    covered = showSettings || showPrivacy || showExitConfirm,
                    onOpenSettings = { showSettings = true },
                    onOpenPrivacy = { showPrivacy = true },
                    onModeChange = settingsViewModel::setMode,
                )
                if (showSettings) {
                    SettingsSheet(
                        viewModel = settingsViewModel,
                        onDismiss = { showSettings = false },
                    )
                }
                if (showPrivacy) PrivacyDialog(onDismiss = { showPrivacy = false })
                if (showExitConfirm) {
                    // State is already persisted continuously, so "Thoát"
                    // can simply finish.
                    ConfirmDialog(
                        title = stringResource(R.string.exit_title),
                        body = stringResource(R.string.exit_message),
                        confirmLabel = stringResource(R.string.exit_confirm),
                        cancelLabel = stringResource(R.string.exit_cancel),
                        onConfirm = { finish() },
                        onDismiss = { showExitConfirm = false },
                    )
                }
            }
        }
    }

    private companion object {
        const val MAX_SPLASH_MS = 1_500L

        // Behind the three navigation buttons: the page background, mostly
        // opaque in light and half in dark.
        const val LIGHT_NAV_SCRIM = 0xE6FFFBEB.toInt()
        const val DARK_NAV_SCRIM = 0x80050813.toInt()
    }
}
