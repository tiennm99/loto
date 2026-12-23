package com.miti99.loto.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.audio.Voice
import com.miti99.loto.settings.AppMode
import com.miti99.loto.settings.Settings
import com.miti99.loto.settings.ThemeSetting
import com.miti99.loto.state.SettingsViewModel
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.ConfirmDialog
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.theme.LotoTheme
import kotlin.math.roundToInt

/**
 * The settings sheet, ported from the web's `SettingsButton.svelte`. Every
 * change applies immediately. Only the middle part scrolls, so the title and
 * "Xong" are always visible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
) {
    val palette = LotoTheme.palette
    val settings by viewModel.settings.collectAsState()
    val voices by viewModel.voices.collectAsState()
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.dialogBg,
        // Too tall for a half-open peek to be useful.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            color = palette.foreground,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                .semantics { heading() },
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        ) {
            ModeSection(settings, viewModel)
            // Only relevant when the caller panel is visible.
            if (settings.mode != AppMode.PLAYER) AutoCallSection(settings, viewModel)
            SoundSection(settings, voices, viewModel)
            TextScaleSection(settings, viewModel)
            ThemeSection(settings, viewModel)
            Section(R.string.settings_empty_color) {
                EmptyCellColorPicker(
                    value = settings.emptyCellColor,
                    onPick = { viewModel.setEmptyCellColor(it) },
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.buttonSecondaryBorder)
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            LotoButton(
                text = stringResource(R.string.settings_reset),
                onClick = { confirmReset = true },
                tone = ButtonTone.OUTLINE,
            )
            LotoButton(
                text = stringResource(R.string.settings_done),
                onClick = onDismiss,
                tone = ButtonTone.ROSE,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.settings_reset_title),
            body = stringResource(R.string.settings_reset_body),
            confirmLabel = stringResource(R.string.settings_reset),
            onConfirm = {
                confirmReset = false
                viewModel.reset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun ModeSection(settings: Settings, viewModel: SettingsViewModel) {
    Section(R.string.settings_mode) {
        ChoiceGroup(
            choices = listOf(
                Choice(
                    AppMode.PLAYER,
                    stringResource(R.string.settings_mode_player),
                    R.drawable.ic_mode_player,
                ),
                Choice(
                    AppMode.MASTER,
                    stringResource(R.string.settings_mode_master),
                    R.drawable.ic_mode_master,
                ),
                Choice(
                    AppMode.BOTH,
                    stringResource(R.string.settings_mode_both),
                    R.drawable.ic_mode_both,
                ),
            ),
            selected = settings.mode,
            onSelect = { viewModel.setMode(it) },
        )
        Hint(
            when (settings.mode) {
                AppMode.PLAYER -> R.string.settings_mode_hint_player
                AppMode.MASTER -> R.string.settings_mode_hint_master
                AppMode.BOTH -> R.string.settings_mode_hint_both
            },
        )
    }
}

@Composable
private fun AutoCallSection(settings: Settings, viewModel: SettingsViewModel) {
    val palette = LotoTheme.palette
    Section(R.string.settings_auto_call) {
        SwitchRow(
            label = stringResource(R.string.settings_auto_call_switch),
            checked = settings.autoCallEnabled,
            onCheckedChange = { viewModel.setAutoCallEnabled(it) },
        )
        if (settings.autoCallEnabled) {
            Text(
                text = stringResource(R.string.settings_auto_call_speed, settings.autoCallSpeed),
                color = palette.buttonSecondaryText,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
            val label = stringResource(R.string.settings_auto_call_speed_label)
            val state = stringResource(R.string.settings_auto_call_speed_state, settings.autoCallSpeed)
            Slider(
                value = settings.autoCallSpeed.toFloat(),
                onValueChange = { viewModel.setAutoCallSpeed(it.roundToInt().coerceIn(1, 10)) },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(
                    thumbColor = palette.title,
                    activeTrackColor = palette.title,
                ),
                modifier = Modifier.semantics {
                    contentDescription = label
                    stateDescription = state
                },
            )
        }
    }
}

@Composable
private fun SoundSection(settings: Settings, voices: List<Voice>, viewModel: SettingsViewModel) {
    Section(R.string.settings_sound) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (settings.mode != AppMode.PLAYER) {
                SwitchRow(
                    label = stringResource(R.string.settings_voice_master),
                    checked = settings.voiceEnabledMaster,
                    onCheckedChange = { viewModel.setVoiceEnabledMaster(it) },
                )
                if (settings.mode == AppMode.BOTH) Hint(R.string.settings_voice_master_hint_both)
            }
            // In both mode the host's voice covers Chờ/Kinh, so while it is on
            // the player's own switch would do nothing.
            val hostAnnounces = settings.mode == AppMode.BOTH && settings.voiceEnabledMaster
            if (settings.mode != AppMode.MASTER && !hostAnnounces) {
                SwitchRow(
                    label = stringResource(R.string.settings_voice_player),
                    checked = settings.voiceEnabledPlayer,
                    onCheckedChange = { viewModel.setVoiceEnabledPlayer(it) },
                )
                if (settings.voiceEnabledPlayer && settings.mode != AppMode.BOTH) {
                    SwitchRow(
                        label = stringResource(R.string.settings_voice_waiting),
                        checked = settings.voiceWaitingNumber,
                        onCheckedChange = { viewModel.setVoiceWaitingNumber(it) },
                    )
                    Hint(R.string.settings_voice_waiting_hint)
                }
            }
        }
        if (voices.size > 1) {
            Text(
                text = stringResource(R.string.settings_voice_picker),
                color = LotoTheme.palette.buttonSecondaryText,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            )
            ChoiceGroup(
                choices = voices.map { Choice(it.id, it.label) },
                selected = settings.voice,
                onSelect = { viewModel.setVoice(it) },
                columns = 2,
            )
        }
    }
}

@Composable
private fun TextScaleSection(settings: Settings, viewModel: SettingsViewModel) {
    val labels = listOf(
        R.string.settings_text_scale_s,
        R.string.settings_text_scale_m,
        R.string.settings_text_scale_l,
        R.string.settings_text_scale_xl,
    )
    Section(R.string.settings_text_scale) {
        ChoiceGroup(
            choices = Settings.BOARD_TEXT_SCALES.mapIndexed { i, scale ->
                Choice(scale, stringResource(labels[i]))
            },
            selected = settings.boardTextScale,
            onSelect = { viewModel.setBoardTextScale(it) },
            // Four labels do not fit side by side at large font scales.
            columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 4,
        )
    }
}

@Composable
private fun ThemeSection(settings: Settings, viewModel: SettingsViewModel) {
    Section(R.string.settings_theme) {
        ChoiceGroup(
            choices = listOf(
                Choice(ThemeSetting.AUTO, stringResource(R.string.settings_theme_auto)),
                Choice(ThemeSetting.LIGHT, stringResource(R.string.settings_theme_light)),
                Choice(ThemeSetting.DARK, stringResource(R.string.settings_theme_dark)),
            ),
            selected = settings.theme,
            onSelect = { viewModel.setTheme(it) },
        )
    }
}

@Composable
private fun Section(titleId: Int, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(titleId),
            color = LotoTheme.palette.foreground,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
private fun Hint(textId: Int) {
    Text(
        text = stringResource(textId),
        color = LotoTheme.palette.subtitle,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        modifier = Modifier.padding(top = 8.dp),
    )
}
