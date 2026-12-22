package com.miti99.loto.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.miti99.loto.R
import com.miti99.loto.ui.theme.LotoTheme

/**
 * Asks before something is lost, with buttons that name what they do. Back
 * and a tap outside mean "cancel".
 */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String = stringResource(R.string.dialog_cancel),
    confirmTone: ButtonTone = ButtonTone.ROSE,
) {
    val palette = LotoTheme.palette
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth()
                .background(palette.dialogBg, RoundedCornerShape(24.dp))
                .padding(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = title,
                    color = palette.foreground,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = body,
                    color = palette.subtitle,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            val buttons: @Composable (Modifier) -> Unit = { buttonModifier ->
                LotoButton(cancelLabel, onDismiss, ButtonTone.OUTLINE, buttonModifier)
                LotoButton(confirmLabel, onConfirm, confirmTone, buttonModifier)
            }
            // Two labels stop fitting side by side at large font scales.
            if (LocalDensity.current.fontScale > 1.3f) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 24.dp),
                ) { buttons(Modifier.fillMaxWidth()) }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 24.dp),
                ) { buttons(Modifier.weight(1f)) }
            }
        }
    }
}
