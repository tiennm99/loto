package com.miti99.loto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miti99.loto.R
import com.miti99.loto.ui.common.ButtonTone
import com.miti99.loto.ui.common.LotoButton
import com.miti99.loto.ui.theme.LotoTheme

/** Title and text of each section, in order. */
private val SECTIONS = listOf(
    R.string.privacy_summary_title to R.string.privacy_summary,
    R.string.privacy_stored_title to R.string.privacy_stored,
    R.string.privacy_backup_title to R.string.privacy_backup,
    R.string.privacy_permissions_title to R.string.privacy_permissions,
    R.string.privacy_third_parties_title to R.string.privacy_third_parties,
    R.string.privacy_links_title to R.string.privacy_links,
    R.string.privacy_retention_title to R.string.privacy_retention,
    R.string.privacy_children_title to R.string.privacy_children,
    R.string.privacy_changes_title to R.string.privacy_changes,
)

/**
 * The privacy policy, bundled so it can be read offline. Only the text
 * scrolls, so the title and "Xong" are always visible.
 */
@Composable
fun PrivacyDialog(onDismiss: () -> Unit) {
    val palette = LotoTheme.palette
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .background(palette.dialogBg, RoundedCornerShape(24.dp))
                .padding(vertical = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.privacy_title),
                color = palette.foreground,
                fontSize = 24.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                    .semantics { heading() },
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                Paragraph(stringResource(R.string.privacy_meta))
                for ((titleId, textId) in SECTIONS) {
                    Column {
                        SectionTitle(titleId)
                        Paragraph(stringResource(textId))
                    }
                }
                Column {
                    SectionTitle(R.string.privacy_contact_title)
                    val url = stringResource(R.string.privacy_contact_url)
                    Text(
                        text = url,
                        color = palette.title,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable(role = Role.Button) { openInBrowser(context, url) }
                            .heightIn(min = 48.dp)
                            .wrapContentHeight(),
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.buttonSecondaryBorder)
            LotoButton(
                text = stringResource(R.string.settings_done),
                onClick = onDismiss,
                tone = ButtonTone.ROSE,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp),
            )
        }
    }
}

@Composable
private fun SectionTitle(titleId: Int) {
    Text(
        text = stringResource(titleId),
        color = LotoTheme.palette.foreground,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun Paragraph(text: String) {
    Text(
        text = text,
        color = LotoTheme.palette.dialogText,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )
}
