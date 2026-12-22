package com.miti99.loto.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

/** The page's vertical scroll, plus where things sit inside the scrolled content. */
class PageScroll(val state: ScrollState) {
    private var content: LayoutCoordinates? = null

    /** Goes right after `verticalScroll(state)`, so it tracks the moving content. */
    val contentModifier: Modifier = Modifier.onPlaced { content = it }

    /** Top of [item] in the scrolled content: the same at any scroll position. */
    fun topOf(item: LayoutCoordinates): Int? {
        val parent = content?.takeIf { it.isAttached } ?: return null
        if (!item.isAttached) return null
        return parent.localPositionOf(item, Offset.Zero).y.roundToInt()
    }
}

/**
 * CSS `position: sticky; top: 0` for one item inside one container: the item
 * follows the top of the viewport while its container is on screen.
 */
class StickyArea(private val page: PageScroll) {
    private var itemTop by mutableIntStateOf(0)
    private var containerBottom by mutableIntStateOf(0)

    val containerModifier: Modifier = Modifier.onGloballyPositioned { coordinates ->
        page.topOf(coordinates)?.let { containerBottom = it + coordinates.size.height }
    }

    // The position is read outside the shifted layout, so it stays the
    // natural one while the item is stuck.
    val itemModifier: Modifier = Modifier
        .zIndex(1f)
        .onGloballyPositioned { coordinates -> page.topOf(coordinates)?.let { itemTop = it } }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                placeable.place(
                    x = 0,
                    y = stickyOffset(page.state.value, itemTop, placeable.height, containerBottom),
                )
            }
        }
}

@Composable
fun rememberStickyArea(page: PageScroll): StickyArea = remember(page) { StickyArea(page) }

/** How far down an item moves so it stays at the viewport top without leaving its container. */
internal fun stickyOffset(scroll: Int, itemTop: Int, itemHeight: Int, containerBottom: Int): Int {
    val room = (containerBottom - itemTop - itemHeight).coerceAtLeast(0)
    return (scroll - itemTop).coerceIn(0, room)
}
