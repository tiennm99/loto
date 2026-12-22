package com.miti99.loto.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Size class of the window, the native counterpart of the web's `wide:` and `sm:` variants. */
data class WindowLayout(
    val width: Dp,
    /** Window height without the system bars, for boards that must fit on screen. */
    val contentHeight: Dp,
    /** A phone held sideways: wide enough for two columns, too short to stack anything. */
    val landscapePhone: Boolean,
) {
    /** Side-by-side layout: tablets, desktop windows and landscape phones. */
    val wide: Boolean get() = landscapePhone || width >= 840.dp

    /** Room for the larger title, bunting and buttons. */
    val roomy: Boolean get() = width >= 600.dp

    val columnGap: Dp get() = if (width >= 1024.dp && !landscapePhone) 48.dp else 24.dp

    companion object {
        fun of(width: Dp, height: Dp, verticalInsets: Dp) = WindowLayout(
            width = width,
            contentHeight = (height - verticalInsets).coerceAtLeast(0.dp),
            landscapePhone = width >= 640.dp && height <= 500.dp && width > height,
        )
    }
}
