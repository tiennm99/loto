package com.miti99.loto.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miti99.loto.ui.theme.LotoTheme

/** One option of a [ChoiceGroup]. */
class Choice<T>(val value: T, val label: String, @param:DrawableRes val icon: Int? = null)

/**
 * Pick-one buttons, [columns] per row. Buttons of a row share the height of
 * the tallest one, so a label that wraps at a large font scale fits.
 */
@Composable
fun <T> ChoiceGroup(
    choices: List<Choice<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = choices.size,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().selectableGroup(),
    ) {
        for (row in choices.chunked(columns)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
                for (choice in row) {
                    ChoiceButton(
                        label = choice.label,
                        icon = choice.icon,
                        selected = choice.value == selected,
                        onClick = { onSelect(choice.value) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceButton(
    label: String,
    @DrawableRes icon: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val palette = LotoTheme.palette
    val shape = RoundedCornerShape(12.dp)
    val border = if (selected) palette.title else palette.buttonSecondaryBorder
    val content = if (selected) palette.title else palette.subtitle
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        modifier = modifier
            .clip(shape)
            .border(2.dp, border, shape)
            .background(if (selected) palette.title.copy(alpha = 0.08f) else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.height(24.dp)) {
                Icon(painter = painterResource(icon), contentDescription = null, tint = content)
            }
        }
        Text(
            text = label,
            color = content,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** The whole row is the switch, so tapping the label also toggles. */
@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LotoTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(2.dp, palette.buttonSecondaryBorder, shape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = palette.buttonSecondaryText,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .background(
                    if (checked) palette.crossWinStroke else palette.buttonSecondaryBorder,
                    CircleShape,
                ),
        ) {
            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .size(24.dp)
                    .background(Color.White, CircleShape),
            )
        }
    }
}
