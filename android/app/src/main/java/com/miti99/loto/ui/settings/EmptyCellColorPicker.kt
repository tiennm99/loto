package com.miti99.loto.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.R
import com.miti99.loto.ui.theme.LotoTheme
import com.miti99.loto.ui.toComposeColor
import kotlin.math.roundToInt

/** Office "Standard Colors" palette (10 swatches), same as the web. Default is Purple. */
private val PRESETS = listOf(
    Preset("#C00000", R.string.settings_empty_color_name_dark_red),
    Preset("#FF0000", R.string.settings_empty_color_name_red),
    Preset("#FFC000", R.string.settings_empty_color_name_orange),
    Preset("#FFFF00", R.string.settings_empty_color_name_yellow),
    Preset("#92D050", R.string.settings_empty_color_name_light_green),
    Preset("#00B050", R.string.settings_empty_color_name_green),
    Preset("#00B0F0", R.string.settings_empty_color_name_light_blue),
    Preset("#0070C0", R.string.settings_empty_color_name_blue),
    Preset("#002060", R.string.settings_empty_color_name_dark_blue),
    Preset("#7030A0", R.string.settings_empty_color_name_purple),
)

/** [nameId] is what screen readers call the colour. */
private class Preset(val hex: String, @param:StringRes val nameId: Int)

/**
 * Empty-cell color control: RGB sliders as the custom picker (the native
 * stand-in for the web's `<input type=color>`) plus the Office preset
 * swatches the web ships.
 */
@Composable
fun EmptyCellColorPicker(
    value: String,
    onPick: (String) -> Unit,
) {
    val palette = LotoTheme.palette
    // The sliders preview through local state and commit once on drag end —
    // per-frame commits would rewrite the preferences file ~250× per drag.
    var draft by remember { mutableStateOf<String?>(null) }
    val shown = draft ?: value
    val color = shown.toComposeColor()
    // roundToInt, not toInt: truncation drifted the untouched channels down
    // on every drag since `draft` is rebuilt from these derived values (M1).
    val r = (color.red * 255).roundToInt()
    val g = (color.green * 255).roundToInt()
    val b = (color.blue * 255).roundToInt()
    val commitDraft: () -> Unit = {
        draft?.let(onPick)
        draft = null
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Caption(stringResource(R.string.settings_empty_color_presets))
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup(),
        ) {
            for (row in PRESETS.chunked(5)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (preset in row) {
                        PresetSwatch(preset, value, onPick, Modifier.weight(1f))
                    }
                }
            }
        }

        Caption(
            stringResource(R.string.settings_empty_color_custom),
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp, 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color)
                    .border(1.dp, palette.buttonSecondaryBorder, RoundedCornerShape(12.dp)),
            )
            Text(
                text = shown.uppercase(),
                color = palette.subtitle,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        ChannelSlider(
            label = "R",
            description = stringResource(R.string.settings_empty_color_red),
            channel = r,
            onChange = { draft = hex(it, g, b) },
            onChangeFinished = commitDraft,
        )
        ChannelSlider(
            label = "G",
            description = stringResource(R.string.settings_empty_color_green),
            channel = g,
            onChange = { draft = hex(r, it, b) },
            onChangeFinished = commitDraft,
        )
        ChannelSlider(
            label = "B",
            description = stringResource(R.string.settings_empty_color_blue),
            channel = b,
            onChange = { draft = hex(r, g, it) },
            onChangeFinished = commitDraft,
        )
    }
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = LotoTheme.palette.subtitle,
        fontSize = 14.sp,
        modifier = modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun ChannelSlider(
    label: String,
    /** Channel name for screen readers; [label] is a bare letter. */
    description: String,
    channel: Int,
    onChange: (Int) -> Unit,
    onChangeFinished: () -> Unit,
) {
    val palette = LotoTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = palette.subtitle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 8.dp).clearAndSetSemantics {},
        )
        Slider(
            value = channel.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            onValueChangeFinished = onChangeFinished,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = palette.title,
                activeTrackColor = palette.title,
            ),
            modifier = Modifier.weight(1f).semantics {
                contentDescription = description
                stateDescription = channel.toString()
            },
        )
        Text(
            text = channel.toString(),
            color = palette.subtitle,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 8.dp).clearAndSetSemantics {},
        )
    }
}

@Composable
private fun PresetSwatch(
    preset: Preset,
    selectedValue: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LotoTheme.palette
    val hexValue = preset.hex
    val selected = selectedValue.equals(hexValue, ignoreCase = true)
    val label = stringResource(R.string.settings_empty_color_pick, stringResource(preset.nameId))
    // The selection ring keeps a gap to the colour, so it shows on any swatch.
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = { onPick(hexValue) },
            )
            .semantics { contentDescription = label }
            .then(
                if (selected) {
                    Modifier
                        .border(3.dp, palette.title, RoundedCornerShape(12.dp))
                        .padding(5.dp)
                } else {
                    Modifier
                },
            )
            .background(hexValue.toComposeColor(), RoundedCornerShape(if (selected) 7.dp else 12.dp))
            .border(
                width = 1.dp,
                color = palette.buttonSecondaryBorder,
                shape = RoundedCornerShape(if (selected) 7.dp else 12.dp),
            ),
    )
}

private fun hex(r: Int, g: Int, b: Int): String =
    "#%02X%02X%02X".format(r, g, b)
