package dev.dimension.flare.ui.component.status

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.dimension.flare.data.model.VideoAutoplay
import dev.dimension.flare.data.model.appearance.GlobalAppearance
import dev.dimension.flare.data.model.appearance.TimelineAppearance
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.platform.PlatformTextStyle
import dev.dimension.flare.ui.humanizer.PlatformFormatter
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.model.UiTranslatableText
import dev.dimension.flare.ui.model.createSampleStatus
import dev.dimension.flare.ui.model.createSampleUser
import dev.dimension.flare.ui.render.toUiPlainText
import dev.dimension.flare.ui.theme.PlatformTheme
import io.github.composefluent.FluentTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ReopenedPostTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        startKoin {
            modules(
                module {
                    single<PlatformFormatter> {
                        object : PlatformFormatter {
                            override fun formatNumber(number: Long) = number.toString()

                            override fun formatRelativeInstant(instant: Instant) = "5m"

                            override fun formatFullInstant(instant: Instant) = "5m"

                            override fun formatAbsoluteInstant(instant: Instant) = "5m"
                        }
                    }
                },
            )
        }
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun aMutedPostStaysOpenAfterReturning() =
        checkReturning {
            CommonStatusComponent(
                item = samplePost().copy(kagariMutedWord = "word"),
                isClickable = false,
            )
        }

    @Test
    fun shownMediaStaysOpenAfterReturning() =
        checkReturning {
            StatusMediasComponent(
                item = samplePost().copy(images = persistentListOf(UiMedia.Image("file:///x.png", "file:///x.png", "Sample", 180f, 320f, false))),
                isQuote = false,
                allowMediaCarousel = false,
                carouselLeadingPadding = 0.dp,
                carouselTrailingPadding = 0.dp,
                onMediaClick = {},
            )
        }

    @Test
    fun revealedSensitiveMediaStaysRevealedAfterReturning() {
        val setOnTimeline =
            showOnTimeline(showMedia = true) {
                StatusMediasComponent(
                    item =
                        samplePost().copy(
                            images = persistentListOf(UiMedia.Image("file:///x.png", "file:///x.png", "Sample", 180f, 320f, true)),
                            sensitive = true,
                        ),
                    isQuote = false,
                    allowMediaCarousel = false,
                    carouselLeadingPadding = 0.dp,
                    carouselTrailingPadding = 0.dp,
                    onMediaClick = {},
                )
            }
        val cover = compose.onAllNodesWithContentDescription("Show sensitive media")
        cover.onFirst().performClick()
        compose.waitForIdle()
        cover.assertCountEquals(0)
        setOnTimeline(false)
        setOnTimeline(true)
        cover.assertCountEquals(0)
    }

    @Test
    fun mediaIsCoveredAfterTurningSensitiveContentOff() {
        var showSensitive by mutableStateOf(true)
        val setOnTimeline =
            showOnTimeline(showMedia = true, showSensitiveContent = { showSensitive }) {
                StatusMediasComponent(
                    item =
                        samplePost().copy(
                            images = persistentListOf(UiMedia.Image("file:///x.png", "file:///x.png", "Sample", 180f, 320f, true)),
                            sensitive = true,
                        ),
                    isQuote = false,
                    allowMediaCarousel = false,
                    carouselLeadingPadding = 0.dp,
                    carouselTrailingPadding = 0.dp,
                    onMediaClick = {},
                )
            }
        val cover = compose.onAllNodesWithContentDescription("Show sensitive media")
        compose.waitForIdle()
        cover.assertCountEquals(0)
        setOnTimeline(false)
        compose.runOnIdle { showSensitive = false }
        setOnTimeline(true)
        cover.assertCountEquals(1)
    }

    private fun checkReturning(post: @Composable () -> Unit) {
        val setOnTimeline = showOnTimeline(showMedia = false, post = post)
        val closed = height()
        compose.onAllNodes(hasClickAction()).onFirst().performClick()
        val opened = height()
        assertTrue(opened > closed, "opened=$opened closed=$closed")
        setOnTimeline(false)
        setOnTimeline(true)
        assertEquals(opened, height())
    }

    private fun showOnTimeline(
        showMedia: Boolean,
        showSensitiveContent: () -> Boolean = { false },
        post: @Composable () -> Unit,
    ): (Boolean) -> Unit {
        var onTimeline by mutableStateOf(true)
        compose.setContent {
            FluentTheme {
                CompositionLocalProvider(
                    LocalGlobalAppearance provides GlobalAppearance(),
                    LocalTimelineAppearance provides
                        TimelineAppearance(
                            showMedia = showMedia,
                            showSensitiveContent = showSensitiveContent(),
                            showPlatformLogo = false,
                            videoAutoplay = VideoAutoplay.NEVER,
                        ),
                    PlatformTextStyle provides PlatformTheme.typography.body,
                    LocalDensity provides Density(1f),
                ) {
                    val holder = rememberSaveableStateHolder()
                    if (onTimeline) {
                        holder.SaveableStateProvider("timeline") {
                            Box(Modifier.width(360.dp).testTag("post")) { post() }
                        }
                    }
                }
            }
        }
        return { value ->
            compose.runOnIdle { onTimeline = value }
            compose.waitForIdle()
        }
    }

    private fun height(): Int {
        compose.waitForIdle()
        return compose
            .onNodeWithTag("post")
            .fetchSemanticsNode()
            .size.height
    }

    private fun samplePost() =
        createSampleStatus(createSampleUser().copy(nameInternal = "Reader".toUiPlainText(), avatar = null)).copy(
            content = UiTranslatableText("Body\nBody\nBody\nBody".toUiPlainText()),
            actions = persistentListOf(),
        )
}
