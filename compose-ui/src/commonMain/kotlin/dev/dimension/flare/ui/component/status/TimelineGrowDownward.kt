package dev.dimension.flare.ui.component.status

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent

internal class ReversedTimelineAnchor(
    val state: LazyStaggeredGridState,
) {
    internal val unplacedShrinks = mutableMapOf<ItemExtent, Int>()
    internal var pass = 0

    fun applyUnplacedShrinks() {
        pass++
        if (unplacedShrinks.isEmpty()) return
        var shift = 0f
        unplacedShrinks.forEach { (extent, height) ->
            shift += height - extent.height
            extent.height = height
            extent.top = -1f
        }
        unplacedShrinks.clear()
        if (shift != 0f && !state.isScrollInProgress) {
            state.dispatchRawDelta(shift)
        }
    }
}

internal val LocalReversedTimelineState =
    compositionLocalOf<ReversedTimelineAnchor?> { null }

internal class ItemExtent {
    var top = 0f
    var height = -1
    var placedPass = -1
}

internal fun Modifier.reversedTimelineAnchor(anchor: ReversedTimelineAnchor?): Modifier =
    if (anchor == null) {
        this
    } else {
        onGloballyPositioned { anchor.applyUnplacedShrinks() }
    }

@Composable
internal fun Modifier.growDownwardInReversedTimeline(): Modifier {
    val anchor = LocalReversedTimelineState.current ?: return this
    val state = anchor.state
    val extent = remember { ItemExtent() }
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val height = placeable.height
        if (extent.height >= 0 && height < extent.height && extent.top >= 0f && extent.placedPass == anchor.pass - 1 && !state.isScrollInProgress) {
            anchor.unplacedShrinks[extent] = height
        } else {
            anchor.unplacedShrinks.remove(extent)
        }
        layout(placeable.width, height) {
            anchor.unplacedShrinks.remove(extent)
            extent.placedPass = anchor.pass
            placeable.place(0, 0)
        }
    }.onGloballyPositioned { coordinates ->
        val top = coordinates.positionInParent().y
        val height = coordinates.size.height
        val previousTop = extent.top
        val previousHeight = extent.height
        extent.top = top
        extent.height = height
        val delta = height - previousHeight
        if (previousHeight < 0 || delta == 0 || previousTop < 0f || state.isScrollInProgress) return@onGloballyPositioned
        val moved = previousTop - top
        val shift = if (delta > 0) moved.coerceIn(0f, delta.toFloat()) else moved.coerceIn(delta.toFloat(), 0f)
        if (shift == 0f) return@onGloballyPositioned
        val consumed = state.dispatchRawDelta(shift)
        extent.top = top + consumed
    }
}
