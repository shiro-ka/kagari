package dev.dimension.flare.ui.component.status

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimelineGrowDownwardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private class Placed(
        val top: Float,
        val bottom: Float,
    )

    private fun run(
        reverseLayout: Boolean,
        initialOffset: Int,
        grow: Int,
        firstIndex: Int = 0,
        bottomPadding: Int = 0,
        watch: Int = grow,
        initialHeight: Int = 100,
        grownHeight: Int = 200,
        forgetPlacements: Boolean = false,
        steadyTop: Boolean = false,
        steps: Int = 1,
        maxLag: Float? = null,
        check: (before: Placed, after: Placed) -> Unit,
    ) {
        val heights = mutableStateMapOf(grow to initialHeight)
        val placed = mutableMapOf<Int, Placed>()
        val frames = mutableListOf<Float>()
        val scroll = LazyStaggeredGridState()
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                CompositionLocalProvider(LocalReversedTimelineState provides if (reverseLayout) scroll else null) {
                    LazyVerticalStaggeredGrid(
                        StaggeredGridCells.Fixed(1),
                        Modifier.size(300.dp, 400.dp),
                        state = scroll,
                        contentPadding = PaddingValues(bottom = bottomPadding.dp),
                        reverseLayout = reverseLayout,
                    ) {
                        items(20, key = { it }) { index ->
                            Box(
                                Modifier
                                    .onGloballyPositioned {
                                        val top = it.positionInParent().y
                                        placed[index] = Placed(top, top + it.size.height)
                                        if (index == watch) frames += top
                                    }.growDownwardInReversedTimeline(index)
                                    .fillMaxWidth()
                                    .height((heights[index] ?: 100).dp),
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        runBlocking { scroll.scrollToItem(firstIndex, initialOffset) }
        composeRule.waitForIdle()
        val before = placed.getValue(watch)
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle {
            if (forgetPlacements) placed.clear()
            frames.clear()
        }
        val lags = mutableListOf<Float>()
        for (step in 1..steps) {
            val content = initialHeight + (grownHeight - initialHeight) * step / steps
            composeRule.runOnUiThread { heights[grow] = content }
            composeRule.mainClock.advanceTimeByFrame()
            placed[grow]?.let { lags += abs(content - (it.bottom - it.top)) }
        }
        repeat(40) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        check(before, placed.getValue(watch))
        if (steadyTop) frames.forEach { assertEquals(before.top, it) }
        maxLag?.let { limit -> assertTrue(lags.take(3).all { it <= 3 * limit } && lags.drop(3).all { it <= limit }, "lags $lags > $limit") }
    }

    @Test
    fun reversedPostWithVisibleTopGrowsDownward() =
        run(reverseLayout = true, initialOffset = 0, grow = 2, steadyTop = true) { before, after ->
            assertEquals(100f, before.top)
            assertEquals(before.top, after.top)
            assertEquals(before.bottom + 100f, after.bottom)
        }

    @Test
    fun reversedNewestPostGrowsDownward() =
        run(reverseLayout = true, initialOffset = 0, grow = 1) { before, after ->
            assertEquals(before.top, after.top)
            assertEquals(before.bottom + 100f, after.bottom)
        }

    @Test
    fun reversedPostCutOffAtTheTopKeepsItsBottom() =
        run(reverseLayout = true, initialOffset = 50, grow = 4) { before, after ->
            assertEquals(-50f, before.top)
            assertEquals(before.bottom, after.bottom)
        }

    @Test
    fun reversedPostInsideTheBottomPaddingLeavesThePostAboveInPlace() =
        run(reverseLayout = true, initialOffset = 0, grow = 0, firstIndex = 1, bottomPadding = 150, watch = 1) { before, after ->
            assertEquals(150f, before.top)
            assertEquals(before.top, after.top)
            assertEquals(before.bottom, after.bottom)
        }

    @Test
    fun normalTimelineIsUnchanged() =
        run(reverseLayout = false, initialOffset = 0, grow = 1) { before, after ->
            assertEquals(before.top, after.top)
            assertEquals(before.bottom + 100f, after.bottom)
        }

    @Test
    fun reversedTallPostShrinkingPastTheBottomKeepsItsTop() =
        run(reverseLayout = true, initialOffset = 700, grow = 1, firstIndex = 1, initialHeight = 1000, grownHeight = 200, forgetPlacements = true, steadyTop = true) { before, after ->
            assertEquals(100f, before.top)
            assertEquals(before.top, after.top)
            assertEquals(before.top + 200f, after.bottom)
        }

    @Test
    fun reversedTallPostShrinkingKeepsThePostAboveInPlace() =
        run(reverseLayout = true, initialOffset = 700, grow = 1, firstIndex = 1, watch = 2, initialHeight = 1000, grownHeight = 200, forgetPlacements = true, steadyTop = true) { before, after ->
            assertEquals(0f, before.top)
            assertEquals(before.top, after.top)
        }

    @Test
    fun reversedPostAnimatingItsOwnHeightIsFollowedFrameByFrame() =
        run(reverseLayout = true, initialOffset = 0, grow = 2, steadyTop = true, steps = 10, maxLag = 10f) { before, after ->
            assertEquals(before.top, after.top)
            assertEquals(before.bottom + 100f, after.bottom)
        }

    @Test
    fun reversedPostAnimatingItsOwnShrinkIsFollowedFrameByFrame() =
        run(reverseLayout = true, initialOffset = 100, grow = 2, initialHeight = 200, grownHeight = 100, steadyTop = true, steps = 10, maxLag = 10f) { before, after ->
            assertEquals(before.top, after.top)
            assertEquals(before.bottom - 100f, after.bottom)
        }
}
