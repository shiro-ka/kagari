package dev.dimension.flare.ui.component.status

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal val LocalReversedTimelineState =
    compositionLocalOf<LazyStaggeredGridState?> { null }

private const val REVERSED_TIMELINE_HEIGHT_MILLIS = 220
private const val FOLLOW_QUIET_FRAMES = 2

private class ReversedItemHeight(
    private val state: LazyStaggeredGridState,
    private val scope: CoroutineScope,
) {
    var index = 0
    var top = -1f
    var clipping = false
    private var width = -1
    private var target = -1
    private var shown = -1
    private val frame = mutableIntStateOf(0)
    private var job: Job? = null
    private var followJob: Job? = null

    fun measure(
        newWidth: Int,
        height: Int,
    ): Int {
        frame.intValue
        if (target < 0 || newWidth != width) {
            width = newWidth
            target = height
            shown = height
            job?.cancel()
            job = null
            return height
        }
        if (height != target) {
            target = height
            if (followJob?.isActive != true) {
                val contentIsAnimating = job?.isActive == true
                job?.cancel()
                job =
                    if (contentIsAnimating) {
                        follow().also { followJob = it }
                    } else {
                        ease(from = shown, to = height)
                    }
            }
        }
        if (job?.isActive != true) shown = target
        return shown
    }

    private fun ease(
        from: Int,
        to: Int,
    ): Job =
        scope.launch {
            val progress = Animatable(from.toFloat())
            progress.animateTo(to.toFloat(), tween(REVERSED_TIMELINE_HEIGHT_MILLIS)) {
                moveTo(value.roundToInt())
            }
            moveTo(to)
        }

    private fun follow(): Job =
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var quietFrames = 0
            while (quietFrames < FOLLOW_QUIET_FRAMES) {
                withFrameNanos { }
                if (shown != target) {
                    moveTo(target)
                    quietFrames = 0
                } else {
                    quietFrames++
                }
            }
        }

    private fun moveTo(height: Int) {
        val delta = height - shown
        if (delta == 0) return
        shown = height
        frame.intValue++
        if (top >= 0f && index >= state.firstVisibleItemIndex && !state.isScrollInProgress) {
            Snapshot.sendApplyNotifications()
            state.dispatchRawDelta(delta.toFloat())
        }
    }
}

@Composable
internal fun Modifier.growDownwardInReversedTimeline(index: Int): Modifier {
    val state = LocalReversedTimelineState.current ?: return this
    val scope = rememberCoroutineScope()
    val item = remember(state) { ReversedItemHeight(state, scope) }
    item.index = index
    return onGloballyPositioned { item.top = it.positionInParent().y }
        .drawWithContent {
            if (item.clipping) {
                clipRect { this@drawWithContent.drawContent() }
            } else {
                drawContent()
            }
        }.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minHeight = 0))
            val height = item.measure(placeable.width, placeable.height).coerceIn(constraints.minHeight, constraints.maxHeight)
            item.clipping = height < placeable.height
            layout(placeable.width, height) {
                placeable.place(0, 0)
            }
        }
}
