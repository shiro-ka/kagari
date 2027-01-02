package dev.dimension.flare.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.ExperimentalMaterial3AdaptiveNavigationSuiteApi
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteColors
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItemColors
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collection.MutableVector
import androidx.compose.runtime.collection.mutableVectorOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.CaretDown
import compose.icons.fontawesomeicons.solid.CaretUp
import compose.icons.fontawesomeicons.solid.Pen
import dev.dimension.flare.R
import dev.dimension.flare.data.model.BottomBarBehavior
import dev.dimension.flare.data.model.BottomBarStyle
import dev.dimension.flare.data.model.resolveBehavior
import dev.dimension.flare.ui.theme.segmentedShapes2
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import soup.compose.material.motion.animation.materialElevationScaleIn
import soup.compose.material.motion.animation.materialElevationScaleOut
import kotlin.math.roundToInt

val LocalBottomBarHeight = androidx.compose.runtime.staticCompositionLocalOf<Dp> { 0.dp }
val LocalBottomBarShowing = androidx.compose.runtime.staticCompositionLocalOf<Boolean> { false }
val LocalFabCompanion = androidx.compose.runtime.staticCompositionLocalOf<FabCompanion?> { null }
val LocalBottomBarCoverage = androidx.compose.runtime.staticCompositionLocalOf<State<Dp?>> { mutableStateOf<Dp?>(null) }

fun PaddingValues.fitBottomBarCoverage(coverage: State<Dp?>): PaddingValues = BottomBarCoveragePaddingValues(this, coverage)

@Stable
private class BottomBarCoveragePaddingValues(
    private val base: PaddingValues,
    private val coverage: State<Dp?>,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = base.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding() = base.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection) = base.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp {
        val bottom = base.calculateBottomPadding()
        return coverage.value?.let { minOf(bottom, it) } ?: bottom
    }
}

class FabCompanionRequest(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
)

@Stable
class FabCompanion {
    var request by mutableStateOf<FabCompanionRequest?>(null)
}

@Stable
private class BottomDockFootprint {
    var covered by mutableStateOf<Float?>(null)
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalSharedTransitionApi::class,
)
@ExperimentalMaterial3AdaptiveNavigationSuiteApi
@Composable
fun NavigationSuiteScaffold2(
    navigationSuiteItems: NavigationSuiteScope2.() -> Unit,
    secondaryItems: NavigationSuiteScope2.() -> Unit,
    wideNavigationRailState: WideNavigationRailState,
    modifier: Modifier = Modifier,
    bottomBarAutoHideEnabled: Boolean = true,
    showFab: Boolean = true,
    onFabClicked: () -> Unit = {},
    layoutType: NavigationSuiteType =
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfoV2()),
    navigationSuiteColors: NavigationSuiteColors = NavigationSuiteDefaults.colors(),
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    railHeader: @Composable (ColumnScope.() -> Unit)? = null,
    footerItems: NavigationSuiteScope2.() -> Unit = {},
    content: @Composable () -> Unit = {},
) {
    var isPodcastShowing by remember { mutableStateOf(false) }
    var isBottomBarExpanded by remember { mutableStateOf(true) }
    val scrollBars = remember { ScrollBars().apply { register { isBottomBarExpanded = true } } }
    val bottomBarStyle = LocalGlobalAppearance.current.bottomBarStyle
    val bottomBarBehavior = LocalGlobalAppearance.current.bottomBarBehavior
    val showBottomBarLabels = LocalGlobalAppearance.current.showBottomBarLabels
    val bottomBarHeight =
        remember(showBottomBarLabels, bottomBarStyle) {
            when {
                bottomBarStyle == BottomBarStyle.FloatingCompact -> 40.dp
                showBottomBarLabels -> 56.dp
                else -> 48.dp
            }
        }
    val bottomBarState =
        remember(
            bottomBarStyle,
            bottomBarBehavior,
            isBottomBarExpanded,
            bottomBarAutoHideEnabled,
        ) {
            BottomBarState.of(
                style = bottomBarStyle,
                behavior = bottomBarBehavior,
                collapsed = !isBottomBarExpanded && bottomBarAutoHideEnabled,
            )
        }
    Surface(
        modifier =
            modifier
                .let {
                    if (bottomBarAutoHideEnabled) {
                        it.floatingToolbarVerticalNestedScroll(
                            expanded = isBottomBarExpanded,
                            onExpand = { isBottomBarExpanded = true },
                            onCollapse = { isBottomBarExpanded = false },
                        )
                    } else {
                        it
                    }
                },
        color = containerColor,
        contentColor = contentColor,
    ) {
        val scope by rememberStateOfItems(navigationSuiteItems)
        val footerScope by rememberStateOfItems(footerItems)
        val secondaryScope by rememberStateOfItems(secondaryItems)

        Row {
            ModalWideNavigationRail(
                hideOnCollapse = layoutType == NavigationSuiteType.NavigationBar,
                state = wideNavigationRailState,
                colors =
                    navigationSuiteColors.wideNavigationRailColors
                        .copy(
                            containerColor = Color.Transparent,
                            modalContainerColor = MaterialTheme.colorScheme.background,
                            modalContentColor = contentColorFor(MaterialTheme.colorScheme.background),
                        ),
                contentPadding = PaddingValues(vertical = 16.dp),
            ) {
                val actualLayoutType =
                    if (layoutType == NavigationSuiteType.NavigationBar) {
                        NavigationSuiteType.NavigationDrawer
                    } else if (layoutType == NavigationSuiteType.NavigationRail) {
                        if (wideNavigationRailState.currentValue == WideNavigationRailValue.Expanded) {
                            NavigationSuiteType.WideNavigationRailExpanded
                        } else {
                            NavigationSuiteType.WideNavigationRailCollapsed
                        }
                    } else {
                        layoutType
                    }
                Column(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement =
                        Arrangement.spacedBy(
                            if (layoutType == NavigationSuiteType.NavigationBar) {
                                0.dp
                            } else {
                                8.dp
                            },
                        ),
                ) {
                    railHeader?.invoke(this)
                    if (layoutType != NavigationSuiteType.NavigationBar) {
                        NavigationSuiteItemGroup(
                            provider = scope,
                            layoutType = layoutType,
                            actualLayoutType = actualLayoutType,
                        )
                    }
                    if (wideNavigationRailState.currentValue == WideNavigationRailValue.Expanded) {
                        NavigationSuiteItemGroup(
                            provider = secondaryScope,
                            layoutType = layoutType,
                            actualLayoutType = actualLayoutType,
                        )
                        if (layoutType == NavigationSuiteType.NavigationBar) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    NavigationSuiteItemGroup(
                        provider = footerScope,
                        layoutType = layoutType,
                        actualLayoutType = actualLayoutType,
                    )
                }
            }
            val dockFootprint = remember { BottomDockFootprint() }
            Box {
                val fabCompanion = remember { FabCompanion() }
                val bottomBarVisible =
                    layoutType == NavigationSuiteType.NavigationBar &&
                        scope.itemList.any { item -> item is NavigationSuiteItem.DefaultItem && item.selected } &&
                        !bottomBarState.isHidden
                val density = LocalDensity.current
                val reservedForBottomBar =
                    if (
                        scope.itemList.any { item ->
                            item is NavigationSuiteItem.DefaultItem && item.selected
                        } && layoutType == NavigationSuiteType.NavigationBar
                    ) {
                        if (bottomBarState.isFloating) {
                            bottomBarHeight + 16.dp
                        } else {
                            bottomBarHeight + 8.dp
                        }
                    } else {
                        0.dp
                    }
                val systemBottom =
                    with(density) {
                        WindowInsets.systemBars
                            .only(
                                WindowInsetsSides.Bottom,
                            ).getBottom(this)
                            .toDp()
                    }
                val latestReserving by rememberUpdatedState(reservedForBottomBar > 0.dp)
                val latestSystemBottom by rememberUpdatedState(systemBottom)
                val latestPodcastHeight by rememberUpdatedState(if (isPodcastShowing) bottomBarHeight else 0.dp)
                val bottomBarCoverage =
                    remember(dockFootprint, density) {
                        derivedStateOf {
                            val measured = dockFootprint.covered
                            if (measured == null || !latestReserving) {
                                null
                            } else {
                                val visible = with(density) { measured.toDp() }
                                maxOf(
                                    if (visible > 0.dp) visible + 4.dp else 0.dp,
                                    latestSystemBottom,
                                ) + latestPodcastHeight
                            }
                        }
                    }
                CompositionLocalProvider(
                    LocalBottomBarHeight provides
                        if (isPodcastShowing) {
                            bottomBarHeight
                        } else {
                            0.dp
                        } + reservedForBottomBar + systemBottom,
                    LocalBottomBarCoverage provides bottomBarCoverage,
                    LocalScrollBars provides scrollBars,
                    LocalBottomBarShowing provides (layoutType == NavigationSuiteType.NavigationBar),
                    LocalFabCompanion provides
                        fabCompanion.takeIf {
                            layoutType == NavigationSuiteType.NavigationBar
                        },
                ) {
                    content.invoke()
                }

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            ).let {
                                if (!bottomBarState.isHidden) {
                                    if (bottomBarState.isFloating) {
                                        it.padding(bottom = bottomBarHeight)
                                    } else {
                                        it.padding(bottom = bottomBarHeight + 24.dp, end = bottomBarHeight)
                                    }
                                } else {
                                    it
                                }
                            }.animateContentSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    PodcastFAB(
                        onVisibilityChanged = {
                            isPodcastShowing = it
                        },
                        modifier =
                            Modifier
                                .let {
                                    if (layoutType == NavigationSuiteType.NavigationBar) {
                                        it
                                    } else {
                                        it.windowInsetsPadding(
                                            WindowInsets.systemBars.only(
                                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                            ),
                                        )
                                    }
                                },
                    )
                }

                BottomDock(
                    state = bottomBarState,
                    barVisible = bottomBarVisible,
                    fabShowing = showFab,
                    footprint = dockFootprint,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                    bar = {
                        SharedTransitionLayout {
                            AnimatedContent(
                                bottomBarState,
                            ) { bottomBarState ->
                                BottomBar(
                                    state = bottomBarState,
                                    provider = scope,
                                    animatedVisibilityScope = this@AnimatedContent,
                                    showBottomBarLabels = showBottomBarLabels,
                                )
                            }
                        }
                    },
                    fab = {
                        androidx.compose.animation.AnimatedVisibility(
                            showFab,
                            enter =
                                materialElevationScaleIn(
                                    initialAlpha = 0f,
                                ),
                            exit =
                                materialElevationScaleOut(
                                    targetAlpha = 0f,
                                ),
                        ) {
                            SharedTransitionLayout {
                                AnimatedContent(
                                    bottomBarState,
                                ) { bottomBarState ->
                                    BottomFab(
                                        state = bottomBarState,
                                        animatedVisibilityScope = this@AnimatedContent,
                                        onFabClicked = onFabClicked,
                                    )
                                }
                            }
                        }
                    },
                    companion = {
                        FabCompanionButton(request = fabCompanion.request)
                    },
                )
            }
        }
    }
}

@Composable
private fun FabCompanionButton(request: FabCompanionRequest?) {
    var lastRequest by remember { mutableStateOf(request) }
    if (request != null) {
        lastRequest = request
    }
    val shown = lastRequest ?: return
    androidx.compose.animation.AnimatedVisibility(
        request != null,
        modifier = Modifier.animatePlacement(),
        enter = materialElevationScaleIn(initialAlpha = 0f),
        exit = materialElevationScaleOut(targetAlpha = 0f),
    ) {
        Glassify(
            onClick = shown.onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(FabCompanionSize),
        ) {
            Icon(
                imageVector = shown.icon,
                contentDescription = shown.contentDescription,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private val FabCompanionSize = 34.dp

@Composable
private fun Modifier.animatePlacement(): Modifier {
    val scope = rememberCoroutineScope()
    val placement = remember { PlacementAnimation() }
    return onPlaced { placement.target = it.positionInParent().round() }
        .offset {
            val target = placement.target ?: return@offset IntOffset.Zero
            val animation = placement.animation ?: Animatable(target, IntOffset.VectorConverter).also { placement.animation = it }
            if (animation.targetValue != target) {
                scope.launch { animation.animateTo(target, spring(stiffness = Spring.StiffnessMediumLow)) }
            }
            animation.value - target
        }
}

private class PlacementAnimation {
    var target: IntOffset? = null
    var animation: Animatable<IntOffset, AnimationVector2D>? = null
}

@Composable
private fun BottomDock(
    state: BottomBarState,
    barVisible: Boolean,
    fabShowing: Boolean,
    footprint: BottomDockFootprint,
    bar: @Composable () -> Unit,
    fab: @Composable () -> Unit,
    companion: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hidden = remember { Animatable(if (barVisible) 0f else 1f) }
    LaunchedEffect(barVisible) {
        hidden.animateTo(if (barVisible) 0f else 1f, spring(stiffness = Spring.StiffnessMediumLow))
    }
    val insets = WindowInsets.systemBars
    Layout(
        contents = listOf(bar, fab, companion),
        modifier = modifier,
    ) { (barMeasurables, fabMeasurables, companionMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val barPlaceables = barMeasurables.map { it.measure(loose) }
        val fabPlaceables = fabMeasurables.map { it.measure(loose) }
        val companionPlaceables = companionMeasurables.map { it.measure(loose) }
        val width = constraints.maxWidth
        val endInset =
            if (layoutDirection == LayoutDirection.Ltr) {
                insets.getRight(this, layoutDirection)
            } else {
                insets.getLeft(this, layoutDirection)
            }
        val startInset =
            if (layoutDirection == LayoutDirection.Ltr) {
                insets.getLeft(this, layoutDirection)
            } else {
                insets.getRight(this, layoutDirection)
            }
        val barWidth = barPlaceables.maxOfOrNull { it.width } ?: 0
        val barHeight = barPlaceables.maxOfOrNull { it.height } ?: 0
        val fabSize =
            fabPlaceables.maxOfOrNull { maxOf(it.width, it.height) }?.takeIf { it > 0 }
                ?: (if (state.isCompact) 40.dp else 56.dp).roundToPx()
        val companionSize = FabCompanionSize.roundToPx()
        val gap = 12.dp.roundToPx()
        val surfaceBottom: Int
        val surfaceTop: Int
        val surfaceEnd: Int
        val fabBottom: Int
        if (state.isFloating) {
            val padding = 8.dp.roundToPx()
            surfaceBottom = insets.getBottom(this) + padding
            surfaceTop = barHeight - padding
            surfaceEnd = barWidth - 16.dp.roundToPx() - endInset
            fabBottom = (surfaceBottom + surfaceTop - fabSize) / 2
        } else {
            surfaceBottom = 0
            surfaceTop = barHeight
            surfaceEnd = barWidth
            fabBottom = surfaceTop + 24.dp.roundToPx()
        }
        val fabStart = width - endInset - 16.dp.roundToPx() - fabSize
        val fabCenterBottom = fabBottom + fabSize / 2
        val besideStart = fabStart - gap - companionSize
        val besideBottom = fabCenterBottom - companionSize / 2
        val besideOverlapsBar =
            besideBottom < surfaceTop &&
                besideBottom + companionSize > surfaceBottom &&
                surfaceEnd > besideStart
        val companionStart: Int
        val companionBottom: Int
        when {
            !state.isFloating -> {
                companionStart = startInset + 16.dp.roundToPx()
                companionBottom = besideBottom
            }
            !fabShowing || !barVisible -> {
                companionStart = fabStart + (fabSize - companionSize) / 2
                companionBottom = besideBottom
            }
            besideOverlapsBar -> {
                companionStart = fabStart + (fabSize - companionSize) / 2
                companionBottom = fabBottom + fabSize + gap
            }
            else -> {
                companionStart = besideStart
                companionBottom = besideBottom
            }
        }
        val dockTop = maxOf(barHeight, fabBottom + fabSize)
        val height = maxOf(dockTop, companionBottom + companionSize)
        val progress = hidden.value
        val slide = (progress * dockTop).roundToInt()
        val covered = (maxOf(surfaceTop, if (fabShowing) fabBottom + fabSize else 0) - slide).coerceAtLeast(0)
        layout(width, height) {
            if (progress < 1f) {
                barPlaceables.forEach { it.placeRelative(0, height - it.height + slide) }
                fabPlaceables.forEach {
                    it.placeRelative(
                        fabStart + (fabSize - it.width) / 2,
                        height - fabBottom - fabSize + (fabSize - it.height) / 2 + slide,
                    )
                }
            }
            companionPlaceables.forEach {
                it.placeRelative(companionStart, height - companionBottom - companionSize)
            }
            val coveredValue = covered.toFloat()
            if (footprint.covered != coveredValue) {
                footprint.covered = coveredValue
            }
        }
    }
}

enum class BottomBarPhase {
    Resting,
    Minimized,
    Hidden,
}

data class BottomBarState(
    val style: BottomBarStyle,
    val phase: BottomBarPhase,
) {
    val isFloating: Boolean
        get() = style != BottomBarStyle.Classic

    val isHidden: Boolean
        get() = phase == BottomBarPhase.Hidden

    val showsAllItems: Boolean
        get() = phase != BottomBarPhase.Minimized

    val isCompact: Boolean
        get() = style == BottomBarStyle.FloatingCompact || phase == BottomBarPhase.Minimized

    val shape: Shape
        get() = if (isFloating) RoundedCornerShape(50) else RoundedCornerShape(0)

    companion object {
        fun of(
            style: BottomBarStyle,
            behavior: BottomBarBehavior,
            collapsed: Boolean,
        ): BottomBarState =
            BottomBarState(
                style = style,
                phase =
                    if (!collapsed) {
                        BottomBarPhase.Resting
                    } else {
                        when (style.resolveBehavior(behavior)) {
                            BottomBarBehavior.AlwaysShow -> BottomBarPhase.Resting
                            BottomBarBehavior.HideOnScroll -> BottomBarPhase.Hidden
                            BottomBarBehavior.MinimizeOnScroll -> BottomBarPhase.Minimized
                        }
                    },
            )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.BottomFab(
    state: BottomBarState,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onFabClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Glassify(
        onClick = onFabClicked,
        shape = CircleShape,
        shadowElevation = 8.dp,
        tonalElevation = 8.dp,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier =
            modifier
                .sharedElement(
                    rememberSharedContentState("compose_fab"),
                    animatedVisibilityScope = animatedVisibilityScope,
                ).size(
                    if (state.isCompact) {
                        40.dp
                    } else {
                        56.dp
                    },
                ),
    ) {
        Icon(
            imageVector = FontAwesomeIcons.Solid.Pen,
            contentDescription = stringResource(id = R.string.compose_title),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun CompactBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .height(32.dp)
                .widthIn(min = 56.dp)
                .clip(CircleShape)
                .background(if (selected) colors.secondaryContainer else Color.Transparent)
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Tab,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        ) {
            icon()
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.BottomBar(
    state: BottomBarState,
    provider: NavigationSuiteItemProvider,
    animatedVisibilityScope: AnimatedVisibilityScope,
    showBottomBarLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val isFloating = state.isFloating

    Glassify(
        shape = state.shape,
        shadowElevation = 8.dp,
        tonalElevation = 8.dp,
        modifier =
            modifier
                .sharedElement(
                    rememberSharedContentState("bottom_surface"),
                    animatedVisibilityScope = animatedVisibilityScope,
                ).let {
                    if (isFloating) {
                        it
                            .padding(
                                horizontal = 16.dp,
                                vertical = 8.dp,
                            ).windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            )
                    } else {
                        it
                    }
                },
    ) {
        Row(
            modifier =
                Modifier
                    .let {
                        if (isFloating) {
                            it
                        } else {
                            it.windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            )
                        }
                    }.padding(
                        horizontal = 12.dp,
                        vertical = 4.dp,
                    ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            provider.itemList.forEachIndexed { index, rawItem ->
                require(rawItem is NavigationSuiteItem.DefaultItem) {
                    "Only default items are supported in the bottom bar. Found: ${rawItem::class.simpleName}"
                }
                val item = rawItem.kagariWithLongClick()
                if ((state.showsAllItems || item.selected) && state.style == BottomBarStyle.FloatingCompact) {
                    CompactBarItem(
                        selected = item.selected,
                        onClick = item.onClick,
                        enabled = item.enabled,
                        interactionSource = item.interactionSource,
                        modifier =
                            item.modifier.sharedElement(
                                rememberSharedContentState("item_$index"),
                                animatedVisibilityScope = animatedVisibilityScope,
                            ),
                    ) {
                        Box(
                            modifier =
                                Modifier.sharedElement(
                                    rememberSharedContentState("item_icon_$index"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                ),
                        ) {
                            NavigationItemIcon(
                                badge = item.badge,
                                icon = item.icon,
                            )
                        }
                    }
                } else if (state.showsAllItems || item.selected) {
                    ShortNavigationBarItem(
                        modifier =
                            item.modifier
                                .sharedElement(
                                    rememberSharedContentState("item_$index"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                ).let {
                                    if (isFloating) {
                                        it
                                    } else {
                                        it.weight(1f)
                                    }
                                },
                        selected = item.selected,
                        onClick = item.onClick,
                        icon = {
                            Box(
                                modifier =
                                    Modifier
                                        .sharedElement(
                                            rememberSharedContentState(
                                                "item_icon_$index",
                                            ),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                        ),
                            ) {
                                NavigationItemIcon(
                                    badge = item.badge,
                                    icon = item.icon,
                                )
                            }
                        },
                        enabled = item.enabled,
                        label = if (!state.isCompact && showBottomBarLabels) item.label else null,
                        interactionSource = item.interactionSource,
                    )
                }
            }
        }
    }
}

private interface NavigationSuiteItemProvider {
    val itemsCount: Int
    val itemList: MutableVector<NavigationSuiteItem>
}

private data class SegmentedGroupPosition(
    val index: Int,
    val size: Int,
)

private fun NavigationSuiteItemProvider.segmentedGroupPosition(
    itemIndex: Int,
    isExpanded: (Int) -> Boolean,
): SegmentedGroupPosition {
    val item = itemList[itemIndex]
    val isExpandable = item is NavigationSuiteItem.ExpandableItem

    var groupStart = itemIndex
    while (groupStart > 0) {
        if (isExpandable && isExpanded(groupStart)) {
            break
        }
        val previousIsExpandable = itemList[groupStart - 1] is NavigationSuiteItem.ExpandableItem
        if (previousIsExpandable != isExpandable) {
            break
        }
        if (isExpandable && isExpanded(groupStart - 1)) {
            break
        }
        groupStart--
    }

    var groupEnd = itemIndex
    while (groupEnd < itemList.size - 1) {
        val nextIsExpandable = itemList[groupEnd + 1] is NavigationSuiteItem.ExpandableItem
        if (nextIsExpandable != isExpandable) {
            break
        }
        if (isExpandable && isExpanded(groupEnd + 1)) {
            break
        }
        if (isExpandable && isExpanded(groupEnd)) {
            break
        }
        groupEnd++
    }

    return SegmentedGroupPosition(
        index = itemIndex - groupStart,
        size = groupEnd - groupStart + 1,
    )
}

@Composable
private fun NavigationSuiteItemGroup(
    provider: NavigationSuiteItemProvider,
    layoutType: NavigationSuiteType,
    actualLayoutType: NavigationSuiteType,
) {
    val expandedStates = remember { mutableStateMapOf<Int, Boolean>() }
    DisposableEffect(provider.itemsCount) {
        expandedStates.keys.removeAll { it >= provider.itemsCount }
        onDispose {}
    }
    if (layoutType == NavigationSuiteType.NavigationBar) {
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            provider.itemList.forEachIndexed { index, item ->
                val groupPosition =
                    provider.segmentedGroupPosition(index) { expandedIndex ->
                        expandedStates[expandedIndex] == true
                    }
                NavigationSuiteSegmentedItem(
                    item = item,
                    index = groupPosition.index,
                    itemsCount = groupPosition.size,
                    expanded = expandedStates[index] == true,
                    onExpandedChange = { expandedStates[index] = it },
                )
            }
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            provider.itemList.forEachIndexed { index, item ->
                when (item) {
                    is NavigationSuiteItem.DefaultItem -> {
                        NavigationSuiteAdaptiveDefaultItem(
                            item = item,
                            actualLayoutType = actualLayoutType,
                            modifier =
                                Modifier.padding(
                                    vertical = 4.dp,
                                ),
                        )
                    }

                    is NavigationSuiteItem.ExpandableItem -> {
                        val groupPosition =
                            provider.segmentedGroupPosition(index) { expandedIndex ->
                                expandedStates[expandedIndex] == true
                            }
                        NavigationSuiteSegmentedItem(
                            item = item,
                            index = groupPosition.index,
                            itemsCount = groupPosition.size,
                            expanded = expandedStates[index] == true,
                            onExpandedChange = { expandedStates[index] = it },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.NavigationSuiteSegmentedItem(
    item: NavigationSuiteItem,
    index: Int,
    itemsCount: Int,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    when (item) {
        is NavigationSuiteItem.DefaultItem -> {
            NavigationSuiteSegmentedDefaultItem(
                item = item,
                index = index,
                itemsCount = itemsCount,
            )
        }

        is NavigationSuiteItem.ExpandableItem -> {
            NavigationSuiteSegmentedExpandableItem(
                item = item,
                index = index,
                itemsCount = itemsCount,
                expanded = expanded,
                onExpandedChange = onExpandedChange,
            )
        }
    }
}

@Composable
private fun NavigationSuiteSegmentedDefaultItem(
    item: NavigationSuiteItem.DefaultItem,
    index: Int,
    itemsCount: Int,
    contentPadding: PaddingValues = ListItemDefaults.ContentPadding,
) {
    SegmentedListItem(
        content = {
            item.label?.invoke()
        },
        onClick = item.onClick,
        shapes =
            ListItemDefaults.segmentedShapes2(
                index,
                itemsCount,
            ),
        leadingContent = item.icon,
        trailingContent = item.badge,
        modifier =
            item.modifier
                .padding(horizontal = 16.dp),
        contentPadding = contentPadding,
    )
}

@Composable
private fun ColumnScope.NavigationSuiteSegmentedExpandableItem(
    item: NavigationSuiteItem.ExpandableItem,
    index: Int,
    itemsCount: Int,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        checked = expanded,
        onCheckedChange = onExpandedChange,
        shapes =
            ListItemDefaults.segmentedShapes2(
                index,
                itemsCount,
            ),
        content = {
            item.label?.invoke()
        },
        leadingContent = item.icon,
        trailingContent = {
            if (item.children.isNotEmpty()) {
                FAIcon(
                    imageVector =
                        if (expanded) {
                            FontAwesomeIcons.Solid.CaretUp
                        } else {
                            FontAwesomeIcons.Solid.CaretDown
                        },
                    contentDescription =
                        stringResource(
                            if (expanded) R.string.expanded else R.string.collapsed,
                        ),
                )
            }
        },
        modifier =
            item.modifier
                .padding(horizontal = 16.dp),
    )
    AnimatedVisibility(expanded) {
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item.children.forEachIndexed { subIndex, subItem ->
                require(subItem is NavigationSuiteItem.DefaultItem) {
                    "Only default items are supported as expandable children. Found: ${subItem::class.simpleName}"
                }
                NavigationSuiteSegmentedDefaultItem(
                    item = subItem,
                    index = subIndex,
                    itemsCount = item.children.size,
                    contentPadding =
                        ListItemDefaults.ContentPadding
                            .plus(PaddingValues(start = 16.dp)),
                )
            }
        }
    }
}

@Composable
private fun NavigationSuiteAdaptiveDefaultItem(
    item: NavigationSuiteItem.DefaultItem,
    actualLayoutType: NavigationSuiteType,
    modifier: Modifier = Modifier,
) {
    val shown = item.kagariWithLongClick()
    androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem(
        modifier = shown.modifier.then(modifier),
        selected = shown.selected,
        onClick = shown.onClick,
        icon = shown.icon,
        enabled = shown.enabled,
        label = shown.label,
        interactionSource = shown.interactionSource,
        navigationSuiteType = actualLayoutType,
        badge = shown.badge,
    )
}

private sealed interface NavigationSuiteItem {
    data class DefaultItem(
        val selected: Boolean,
        val onClick: () -> Unit,
        val icon: @Composable () -> Unit,
        val modifier: Modifier,
        val enabled: Boolean,
        val label: @Composable (() -> Unit)?,
        val alwaysShowLabel: Boolean,
        val badge: (@Composable () -> Unit)?,
        val colors: NavigationSuiteItemColors?,
        val interactionSource: MutableInteractionSource?,
        val onLongClick: (() -> Unit)? = null,
    ) : NavigationSuiteItem

    data class ExpandableItem(
        val icon: @Composable () -> Unit,
        val modifier: Modifier,
        val enabled: Boolean,
        val label: @Composable (() -> Unit)?,
        val alwaysShowLabel: Boolean,
        val colors: NavigationSuiteItemColors?,
        val children: MutableVector<NavigationSuiteItem>,
    ) : NavigationSuiteItem
}

/** The scope associated with the [NavigationSuiteScope]. */
@ExperimentalMaterial3AdaptiveNavigationSuiteApi
interface NavigationSuiteScope2 {
    /**
     * This function sets the parameters of the default Material navigation item to be used with the
     * Navigation Suite Scaffold. The item is called in [NavigationSuite], according to the
     * current [NavigationSuiteType].
     *
     * For specifics about each item component, see [NavigationBarItem], [NavigationRailItem], and
     * [NavigationDrawerItem].
     *
     * @param selected whether this item is selected
     * @param onClick called when this item is clicked
     * @param icon icon for this item, typically an [Icon]
     * @param modifier the [Modifier] to be applied to this item
     * @param enabled controls the enabled state of this item. When `false`, this component will not
     * respond to user input, and it will appear visually disabled and disabled to accessibility
     * services. Note: as of now, for [NavigationDrawerItem], this is always `true`.
     * @param label the text label for this item
     * @param alwaysShowLabel whether to always show the label for this item. If `false`, the label will
     * only be shown when this item is selected. Note: for [NavigationDrawerItem] this is always `true`
     * @param badge optional badge to show on this item
     * @param colors [NavigationSuiteItemColors] that will be used to resolve the colors used for this
     * item in different states.
     * @param interactionSource an optional hoisted [MutableInteractionSource] for observing and
     * emitting [Interaction]s for this item. You can use this to change the item's appearance
     * or preview the item in different states. Note that if `null` is provided, interactions will
     * still happen internally.
     */
    fun item(
        selected: Boolean,
        onClick: () -> Unit,
        icon: @Composable () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        label: @Composable (() -> Unit)? = null,
        alwaysShowLabel: Boolean = true,
        badge: (@Composable () -> Unit)? = null,
        colors: NavigationSuiteItemColors? = null,
        interactionSource: MutableInteractionSource? = null,
        onLongClick: (() -> Unit)? = null,
    )

    fun expandableItem(
        icon: @Composable () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        label: @Composable (() -> Unit)? = null,
        alwaysShowLabel: Boolean = true,
        colors: NavigationSuiteItemColors? = null,
        children: NavigationSuiteScope2.() -> Unit,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveNavigationSuiteApi::class)
private class NavigationSuiteScopeImpl :
    NavigationSuiteScope2,
    NavigationSuiteItemProvider {
    override fun item(
        selected: Boolean,
        onClick: () -> Unit,
        icon: @Composable () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        label: @Composable (() -> Unit)?,
        alwaysShowLabel: Boolean,
        badge: (@Composable () -> Unit)?,
        colors: NavigationSuiteItemColors?,
        interactionSource: MutableInteractionSource?,
        onLongClick: (() -> Unit)?,
    ) {
        itemList.add(
            NavigationSuiteItem.DefaultItem(
                selected = selected,
                onClick = onClick,
                icon = icon,
                modifier = modifier,
                enabled = enabled,
                label = label,
                alwaysShowLabel = alwaysShowLabel,
                badge = badge,
                colors = colors,
                interactionSource = interactionSource,
                onLongClick = onLongClick,
            ),
        )
    }

    override fun expandableItem(
        icon: @Composable (() -> Unit),
        modifier: Modifier,
        enabled: Boolean,
        label: @Composable (() -> Unit)?,
        alwaysShowLabel: Boolean,
        colors: NavigationSuiteItemColors?,
        children: NavigationSuiteScope2.() -> Unit,
    ) {
        itemList.add(
            NavigationSuiteItem.ExpandableItem(
                icon = icon,
                modifier = modifier,
                enabled = enabled,
                label = label,
                alwaysShowLabel = alwaysShowLabel,
                colors = colors,
                children =
                    NavigationSuiteScopeImpl()
                        .apply {
                            children.invoke(this)
                        }.itemList,
            ),
        )
    }

    override val itemList: MutableVector<NavigationSuiteItem> = mutableVectorOf()

    override val itemsCount: Int
        get() = itemList.size
}

@OptIn(ExperimentalMaterial3AdaptiveNavigationSuiteApi::class)
@Composable
private fun rememberStateOfItems(content: NavigationSuiteScope2.() -> Unit): State<NavigationSuiteItemProvider> {
    val latestContent = rememberUpdatedState(content)
    return remember {
        derivedStateOf { NavigationSuiteScopeImpl().apply(latestContent.value) }
    }
}

@Composable
private fun NavigationItemIcon(
    icon: @Composable () -> Unit,
    badge: (@Composable () -> Unit)? = null,
) {
    val iconContent = remember(icon) { movableContentOf(icon) }
    if (badge != null) {
        BadgedBox(badge = { badge.invoke() }) {
            iconContent.invoke()
        }
    } else {
        iconContent.invoke()
    }
}

@Composable
private fun NavigationSuiteItem.DefaultItem.kagariWithLongClick(): NavigationSuiteItem.DefaultItem {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val longClick by rememberUpdatedState(onLongClick)
    val timeout = LocalViewConfiguration.current.longPressTimeoutMillis
    val fired = remember { BooleanArray(1) }
    LaunchedEffect(source, timeout) {
        var job: Job? = null
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    fired[0] = false
                    job?.cancel()
                    job =
                        launch {
                            delay(timeout)
                            longClick?.let {
                                fired[0] = true
                                it()
                            }
                        }
                }

                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    job?.cancel()
                }
            }
        }
    }
    if (onLongClick == null) return this
    val click = onClick
    return copy(
        interactionSource = source,
        onClick = {
            if (fired[0]) {
                fired[0] = false
            } else {
                click()
            }
        },
    )
}
