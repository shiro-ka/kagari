package dev.dimension.flare.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.ExperimentalMaterial3AdaptiveNavigationSuiteApi
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.AnglesUp
import compose.icons.fontawesomeicons.solid.Bars
import compose.icons.fontawesomeicons.solid.Bell
import compose.icons.fontawesomeicons.solid.ClockRotateLeft
import compose.icons.fontawesomeicons.solid.Gear
import compose.icons.fontawesomeicons.solid.House
import compose.icons.fontawesomeicons.solid.MagnifyingGlass
import compose.icons.fontawesomeicons.solid.Pen
import compose.icons.fontawesomeicons.solid.PenToSquare
import compose.icons.fontawesomeicons.solid.Robot
import compose.icons.fontawesomeicons.solid.SquareRss
import compose.icons.fontawesomeicons.solid.TableList
import dev.dimension.flare.R
import dev.dimension.flare.common.Locale
import dev.dimension.flare.di.koinGet
import dev.dimension.flare.feature.plugin.login.PluginOAuthCallbackCoordinatorV1
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.common.OnNewIntent
import dev.dimension.flare.ui.common.isLoginCallbackDeepLink
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FabCompanionRequest
import dev.dimension.flare.ui.component.InAppNotificationComponent
import dev.dimension.flare.ui.component.LocalFabCompanion
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalKagariLinkLongPress
import dev.dimension.flare.ui.component.LocalScrollBars
import dev.dimension.flare.ui.component.NavigationSuiteScaffold2
import dev.dimension.flare.ui.component.RichText
import dev.dimension.flare.ui.component.TabIcon
import dev.dimension.flare.ui.component.TopLevelBackStack
import dev.dimension.flare.ui.model.asText
import dev.dimension.flare.ui.model.asType
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.onLoading
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.HomeTabsPresenter
import dev.dimension.flare.ui.presenter.home.AllNotificationBadgePresenter
import dev.dimension.flare.ui.presenter.home.CanComposePresenter
import dev.dimension.flare.ui.presenter.home.DeepLinkPresenter
import dev.dimension.flare.ui.presenter.home.KagariDecksPresenter
import dev.dimension.flare.ui.presenter.home.LoggedInPresenter
import dev.dimension.flare.ui.presenter.home.SecondaryTabsPresenter
import dev.dimension.flare.ui.presenter.home.UserPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.AiAgentEnabledPresenter
import dev.dimension.flare.ui.route.Route
import dev.dimension.flare.ui.route.Router
import dev.dimension.flare.ui.route.isKagariInAppOnlyDeeplink
import dev.dimension.flare.ui.screen.splash.SplashScreen
import kotlinx.coroutines.launch
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(
    ExperimentalMaterial3AdaptiveNavigationSuiteApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalSharedTransitionApi::class,
)
@Composable
internal fun HomeScreen(afterInit: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val state by producePresenter { presenter(uriHandler = uriHandler) }
    // The presenter is retained by a ViewModel, so keep its UI-owned handler current.
    SideEffect {
        state.updateUriHandler(uriHandler)
    }
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val pluginOAuthCallbacks = remember { koinGet<PluginOAuthCallbackCoordinatorV1>() }
    state.tabs
        .onSuccess { tabs ->
            val currentRoute =
                remember(
                    tabs,
                    state.topLevelBackStack.takeSuccess()?.topLevelKey,
                ) {
                    state.topLevelBackStack.takeSuccess()?.topLevelKey ?: tabs.first().route
                }
            OnNewIntent(
                withOnCreateIntent = true,
            ) {
                it.dataString?.let { url ->
                    when {
                        pluginOAuthCallbacks.canHandle(url) -> {
                            coroutineScope.launch {
                                runCatching { pluginOAuthCallbacks.handle(url, Locale.language) }
                            }
                        }

                        !url.isLoginCallbackDeepLink() && !url.isKagariInAppOnlyDeeplink() -> {
                            state.deeplinkPresenter.handle(url)
                        }
                    }
                }
            }
            LaunchedEffect(Unit) {
                afterInit.invoke()
            }
            val kagariLoggedOut = state.loggedInState.takeSuccess() == false
            val layoutType =
                NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(
                    currentWindowAdaptiveInfoV2(),
                ).kagariLayoutType(kagariLoggedOut)
            val deckList = state.decks.takeSuccess()
            val deckButton = LocalGlobalAppearance.current.kagariDeckButton
            var showDeckSheet by remember { mutableStateOf(false) }
            val homeRoute = HomeTabsPresenter.State.HomeTabs.Home.route
            val switchDeck: (String) -> Unit = { id ->
                state.switchDeck(id)
                if (currentRoute != homeRoute) {
                    state.navigate(homeRoute)
                }
                state.showDeck()
            }
            if (showDeckSheet && deckList != null) {
                KagariDeckSheet(
                    decks = deckList,
                    onDismiss = { showDeckSheet = false },
                    onSwitch = switchDeck,
                    onAdd = state::addDeck,
                    onRename = state::renameDeck,
                    onRemove = state::removeDeck,
                )
            }
            Box {
                NavigationSuiteScaffold2(
                    wideNavigationRailState = state.wideNavigationRailState,
                    modifier = Modifier.fillMaxSize(),
                    layoutType = layoutType,
                    showFab =
                        state.canComposeState.takeSuccess() == true &&
                            state.topLevelBackStack.takeSuccess()?.currentKey is Route.Home,
                    onFabClicked = {
                        state.navigate(Route.Compose.New)
                    },
                    navigationSuiteColors =
                        NavigationSuiteDefaults.colors(
                            navigationBarContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                    railHeader = {
                        if (layoutType == NavigationSuiteType.NavigationRail) {
                            IconButton(
                                onClick = {
                                    state.openDrawer()
                                },
                                modifier =
                                    Modifier
                                        .padding(
                                            horizontal = 24.dp,
                                        ).padding(top = 12.dp, bottom = 4.dp),
                            ) {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.Bars,
                                    contentDescription = stringResource(R.string.open_navigation_menu),
                                )
                            }

                            if (layoutType == NavigationSuiteType.NavigationRail &&
                                state.canComposeState.takeSuccess() == true
                            ) {
                                SharedTransitionLayout {
                                    AnimatedContent(
                                        state.wideNavigationRailState.currentValue,
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                    ) { railState ->
                                        when (railState) {
                                            WideNavigationRailValue.Collapsed -> {
                                                FloatingActionButton(
                                                    onClick = {
                                                        state.navigate(Route.Compose.New)
                                                    },
                                                    elevation =
                                                        FloatingActionButtonDefaults.elevation(
                                                            defaultElevation = 0.dp,
                                                        ),
                                                    modifier =
                                                        Modifier
                                                            .sharedElement(
                                                                rememberSharedContentState(key = "compose"),
                                                                animatedVisibilityScope = this@AnimatedContent,
                                                            ),
                                                ) {
                                                    FAIcon(
                                                        imageVector = FontAwesomeIcons.Solid.Pen,
                                                        contentDescription = stringResource(id = R.string.compose_title),
                                                    )
                                                }
                                            }

                                            WideNavigationRailValue.Expanded -> {
                                                ExtendedFloatingActionButton(
                                                    onClick = {
                                                        state.navigate(Route.Compose.New)
                                                    },
                                                    icon = {
                                                        FAIcon(
                                                            imageVector = FontAwesomeIcons.Solid.Pen,
                                                            contentDescription =
                                                                stringResource(
                                                                    id = R.string.compose_title,
                                                                ),
                                                        )
                                                    },
                                                    text = {
                                                        Text(text = stringResource(id = R.string.compose_title))
                                                    },
                                                    elevation =
                                                        FloatingActionButtonDefaults.elevation(
                                                            defaultElevation = 0.dp,
                                                        ),
                                                    modifier =
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .sharedElement(
                                                                rememberSharedContentState(key = "compose"),
                                                                animatedVisibilityScope = this@AnimatedContent,
                                                            ),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    navigationSuiteItems = kagariNavItems(kagariLoggedOut) {
                        tabs.forEach { tab ->
                            item(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    if (currentRoute == tab.route) {
                                        state.reselect()
                                    } else {
                                        state.navigate(tab.route)
                                    }
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(id = tab.title),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.title),
                                    )
                                },
                                badge =
                                    if (tab == HomeTabsPresenter.State.HomeTabs.Notifications) {
                                        {
                                            if (state.notificationState.count > 0) {
                                                Badge {
                                                    Text(text = state.notificationState.count.toString())
                                                }
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                onLongClick =
                                    if (tab == HomeTabsPresenter.State.HomeTabs.Home) {
                                        {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.LongPress,
                                            )
                                            state.navigate(Route.AccountSelection)
                                        }
                                    } else {
                                        null
                                    },
                            )
                        }
                        if (deckList != null && deckButton.kagariShows(deckList.size)) {
                            item(
                                selected = false,
                                onClick = {
                                    showDeckSheet = true
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.TableList,
                                        contentDescription = stringResource(id = R.string.kagari_deck_title),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = R.string.kagari_deck_title),
                                    )
                                },
                                onLongClick = {
                                    deckList.kagariNextDeckId()?.let { id ->
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.LongPress,
                                        )
                                        switchDeck(id)
                                    }
                                },
                            )
                        }
                    },
                    secondaryItems = kagariNavItems(kagariLoggedOut) {
                        if (layoutType != NavigationSuiteType.NavigationBar) {
                            item(
                                selected = currentRoute is Route.DraftBox,
                                onClick = {
                                    state.navigate(Route.DraftBox)
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.PenToSquare,
                                        contentDescription = stringResource(id = R.string.draft_box_title),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.draft_box_title))
                                },
                            )
                            item(
                                selected = currentRoute is Route.Rss.Sources,
                                onClick = {
                                    state.navigate(Route.Rss.Sources)
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.SquareRss,
                                        contentDescription = stringResource(id = R.string.settings_rss_management_title),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.settings_rss_management_title))
                                },
                            )
                            item(
                                selected = currentRoute is Route.Settings.LocalHistory,
                                onClick = {
                                    state.navigate(Route.Settings.LocalHistory)
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.ClockRotateLeft,
                                        contentDescription = stringResource(id = R.string.settings_local_history_title),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.settings_local_history_title))
                                },
                            )
                            if (state.aiAgentEnabled) {
                                item(
                                    selected = currentRoute is Route.Settings.AgentHistory,
                                    onClick = {
                                        state.navigate(Route.Settings.AgentHistory)
                                    },
                                    icon = {
                                        FAIcon(
                                            imageVector = FontAwesomeIcons.Solid.Robot,
                                            contentDescription = stringResource(id = R.string.agent_history_title),
                                        )
                                    },
                                    label = {
                                        Text(text = stringResource(id = R.string.agent_history_title))
                                    },
                                )
                            }
                        }
                        state.secondaryTabsState.onSuccess { secondaryTabs ->
                            secondaryTabs.forEach { item ->
                                expandableItem(
                                    icon = {
                                        item.user.onSuccess {
                                            AvatarComponent(it.avatar)
                                        }
                                    },
                                    label = {
                                        Column {
                                            item.user.onSuccess {
                                                RichText(it.name)
                                                Text(
                                                    it.handle.display,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                        }
                                    },
                                    children = {
                                        item.tabs.forEach {
                                            val direction = getDirection(it)
                                            if (direction != null) {
                                                item(
                                                    selected = currentRoute == direction,
                                                    onClick = {
                                                        if (currentRoute == direction) {
                                                            state.reselect()
                                                        } else {
                                                            state.navigate(direction)
                                                        }
                                                    },
                                                    icon = {
                                                        TabIcon(
                                                            icon = it.icon.asType(),
                                                            title = it.title.asText(),
                                                            iconOnly = true,
                                                        )
                                                    },
                                                    label = {
                                                        dev.dimension.flare.ui.component.Text(
                                                            text = it.title.asText(),
                                                        )
                                                    },
//                                                badge =
//                                                    if (it is AllNotificationTabItem) {
//                                                        {
//                                                            if (state.notificationState.count > 0) {
//                                                                Badge {
//                                                                    Text(text = state.notificationState.count.toString())
//                                                                }
//                                                            }
//                                                        }
//                                                    } else {
//                                                        null
//                                                    },
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    },
                    footerItems = kagariNavItems(kagariLoggedOut) {
                        if (layoutType == NavigationSuiteType.NavigationBar) {
                            item(
                                selected = currentRoute is Route.DraftBox,
                                onClick = {
                                    state.navigate(Route.DraftBox)
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.PenToSquare,
                                        contentDescription = stringResource(id = R.string.draft_box_title),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.draft_box_title))
                                },
                            )
                            item(
                                selected = currentRoute is Route.Rss.Sources,
                                onClick = {
                                    state.navigate(Route.Rss.Sources)
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.SquareRss,
                                        contentDescription = stringResource(id = R.string.settings_rss_management_title),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.settings_rss_management_title))
                                },
                            )
                            item(
                                selected = currentRoute is Route.Settings.LocalHistory,
                                onClick = {
                                    state.navigate(Route.Settings.LocalHistory)
                                },
                                icon = {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.ClockRotateLeft,
                                        contentDescription = stringResource(id = R.string.settings_local_history_title),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.settings_local_history_title))
                                },
                            )
                            if (state.aiAgentEnabled) {
                                item(
                                    selected = currentRoute is Route.Settings.AgentHistory,
                                    onClick = {
                                        state.navigate(Route.Settings.AgentHistory)
                                    },
                                    icon = {
                                        FAIcon(
                                            imageVector = FontAwesomeIcons.Solid.Robot,
                                            contentDescription = stringResource(id = R.string.agent_history_title),
                                        )
                                    },
                                    label = {
                                        Text(text = stringResource(id = R.string.agent_history_title))
                                    },
                                )
                            }
                        }
                        item(
                            selected = currentRoute is Route.Settings.Main,
                            onClick = {
                                state.navigate(Route.Settings.Main)
                            },
                            icon = {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.Gear,
                                    contentDescription = stringResource(id = R.string.settings_title),
                                )
                            },
                            label = {
                                Text(text = stringResource(id = R.string.settings_title))
                            },
                        )
                    },
                ) {
                    CompositionLocalProvider(
                        LocalUriHandler provides
                            remember {
                                object : UriHandler {
                                    override fun openUri(uri: String) {
                                        state.deeplinkPresenter.handle(uri)
                                    }
                                }
                            },
                        LocalScrollToTopRegistry provides state.scrollToTopRegistry,
                        LocalKagariLinkLongPress provides rememberKagariHashtagLongPress(state::navigate),
                    ) {
                        Router(
                            backStack =
                                state.topLevelBackStack.takeSuccess()?.backStack
                                    ?: remember {
                                        androidx.compose.runtime.mutableStateListOf(
                                            currentRoute,
                                        )
                                    },
                            openDrawer = {
                                state.openDrawer()
                            },
                            navigate = state::navigate,
                            onBack = state::goBack,
                        )
                    }
                }
                InAppNotificationComponent(
                    modifier = Modifier.align(Alignment.TopCenter),
                    onRelogin = {
                        state.navigate(Route.ServiceSelect.Relogin(it))
                    },
                    onOpenDrafts = {
                        state.navigate(Route.DraftBox)
                    },
                )
            }
        }.onLoading {
            SplashScreen()
        }
}

private fun getDirection(data: SecondaryTabsPresenter.Tab): Route? =
    when (val target = data.destination) {
        is SecondaryTabsPresenter.Destination.Route -> {
            Route.from(target.route)
        }

        is SecondaryTabsPresenter.Destination.Timeline -> {
            Route.Timeline(target.tabItem)
        }
    }

private val HomeTabsPresenter.State.HomeTabs.route: Route
    get() =
        when (this) {
            HomeTabsPresenter.State.HomeTabs.Home -> Route.Home
            HomeTabsPresenter.State.HomeTabs.Notifications -> Route.Notification
            HomeTabsPresenter.State.HomeTabs.Discover -> Route.Discover
        }
private val HomeTabsPresenter.State.HomeTabs.title: Int
    get() =
        when (this) {
            HomeTabsPresenter.State.HomeTabs.Home -> R.string.home_tab_home_title
            HomeTabsPresenter.State.HomeTabs.Notifications -> R.string.home_tab_notifications_title
            HomeTabsPresenter.State.HomeTabs.Discover -> R.string.home_tab_discover_title
        }

private val HomeTabsPresenter.State.HomeTabs.icon: ImageVector
    get() =
        when (this) {
            HomeTabsPresenter.State.HomeTabs.Home -> FontAwesomeIcons.Solid.House
            HomeTabsPresenter.State.HomeTabs.Notifications -> FontAwesomeIcons.Solid.Bell
            HomeTabsPresenter.State.HomeTabs.Discover -> FontAwesomeIcons.Solid.MagnifyingGlass
        }

@Composable
private fun presenter(uriHandler: UriHandler) =
    run {
        val currentUriHandler = remember { mutableStateOf(uriHandler) }
        val secondaryTabsPresenter = remember { SecondaryTabsPresenter() }.invoke()
        val loggedInState = remember { LoggedInPresenter() }.invoke()
        val canComposeState = remember { CanComposePresenter() }.invoke()
        val wideNavigationRailState = rememberWideNavigationRailState()
        val tabs =
            remember {
                HomeTabsPresenter()
            }.invoke()
        val scrollToTopRegistry =
            remember {
                ScrollToTopRegistry()
            }
        val notificationState =
            remember {
                AllNotificationBadgePresenter()
            }.invoke()
        val aiAgentEnabledState =
            remember {
                AiAgentEnabledPresenter()
            }.invoke()
        val decksState =
            remember {
                KagariDecksPresenter()
            }.invoke()
        val firstDirection =
            remember(tabs.tabs) {
                tabs.tabs.map {
                    it.first().route
                }
            }
        val topLevelBackStack =
            remember(firstDirection) {
                firstDirection.map {
                    TopLevelBackStack(it)
                }
            }
        val topLevelRoutes =
            remember(tabs.tabs, aiAgentEnabledState.enabled) {
                tabs.tabs.map { state ->
                    state.map { it.route }.toSet() +
                        buildSet {
                            addAll(
                                setOf(
                                    Route.Settings.Main,
                                    Route.DraftBox,
                                    Route.Rss.Sources,
                                    Route.Settings.LocalHistory,
                                ),
                            )
                            if (aiAgentEnabledState.enabled) {
                                add(Route.Settings.AgentHistory)
                            }
                        }
                }
            }
        val scope = rememberCoroutineScope()
        val deeplinkPresenter =
            remember(topLevelBackStack, topLevelRoutes) {
                DeepLinkPresenter(
                    onRoute = {
                        val route = Route.from(it)
                        if (route != null) {
                            navigate(
                                route = route,
                                topLevelBackStack = topLevelBackStack.takeSuccess(),
                                topLevelRoutes = topLevelRoutes.takeSuccess(),
                                wideNavigationRailState = wideNavigationRailState,
                                scope = scope,
                            )
                        }
                    },
                    onLink = {
                        currentUriHandler.value.openUri(it)
                    },
                )
            }.invoke()
        object {
            val secondaryTabsState = secondaryTabsPresenter.items
            val notificationState = notificationState
            val tabs = tabs.tabs
            val scrollToTopRegistry = scrollToTopRegistry
            val deeplinkPresenter = deeplinkPresenter
            val topLevelBackStack = topLevelBackStack
            val wideNavigationRailState = wideNavigationRailState
            val loggedInState = loggedInState.isLoggedIn
            val canComposeState = canComposeState.canCompose
            val aiAgentEnabled = aiAgentEnabledState.enabled
            val decks = decksState.decks

            fun switchDeck(id: String) {
                decksState.switchTo(id)
            }

            fun addDeck(name: String) {
                decksState.addFromCurrent(name)
            }

            fun renameDeck(
                id: String,
                name: String,
            ) {
                decksState.rename(id, name)
            }

            fun removeDeck(id: String) {
                decksState.remove(id)
            }

            fun updateUriHandler(uriHandler: UriHandler) {
                currentUriHandler.value = uriHandler
            }

            fun navigate(route: Route) {
                navigate(
                    route = route,
                    topLevelBackStack = topLevelBackStack.takeSuccess(),
                    topLevelRoutes = topLevelRoutes.takeSuccess(),
                    wideNavigationRailState = wideNavigationRailState,
                    scope = scope,
                )
            }

            fun showDeck() {
                val backStack = topLevelBackStack.takeSuccess() ?: return
                if (backStack.currentKey != Route.TabSettings) backStack.popToTopLevel()
            }

            fun goBack() {
                topLevelBackStack.takeSuccess()?.removeLast()
            }

            fun reselect() {
                if (topLevelBackStack.takeSuccess()?.popToTopLevel() != true) {
                    scrollToTopRegistry.scrollToTop()
                }
            }

            fun openDrawer() {
                scope.launch {
                    wideNavigationRailState.toggle()
                }
            }
        }
    }

private fun navigate(
    route: Route,
    topLevelBackStack: TopLevelBackStack<Route>?,
    topLevelRoutes: Set<Route>?,
    wideNavigationRailState: WideNavigationRailState,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    if (topLevelBackStack == null) return
    if (topLevelRoutes?.contains(route) == true) {
        topLevelBackStack.addTopLevel(route)
    } else {
        topLevelBackStack.add(route)
    }
    scope.launch {
        wideNavigationRailState.collapse()
    }
}

@Composable
private fun userPresenter(accountType: AccountType) =
    run {
        remember(accountType) { UserPresenter(accountType, null) }.invoke().user
    }

private class ScrollToTopRegistry {
    private val callbacks = mutableSetOf<() -> Unit>()

    fun registerCallback(callback: () -> Unit) {
        callbacks.add(callback)
    }

    fun unregisterCallback(callback: () -> Unit) {
        callbacks.remove(callback)
    }

    fun scrollToTop() {
        callbacks.forEach { it.invoke() }
    }
}

private val LocalScrollToTopRegistry =
    androidx.compose.runtime.staticCompositionLocalOf<ScrollToTopRegistry?> {
        null
    }

@Composable
internal fun RegisterTabCallback(
    lazyListState: LazyStaggeredGridState,
    onRefresh: () -> Unit,
    onScrollToTop: (() -> Unit)? = null,
    canRefreshAtTop: Boolean = true,
    startIcon: ImageVector = FontAwesomeIcons.Solid.AnglesUp,
) {
    val onRefreshState by rememberUpdatedState(onRefresh)
    val onScrollToTopState by rememberUpdatedState(onScrollToTop)
    val canRefreshAtTopState by rememberUpdatedState(canRefreshAtTop)
    val tabState = LocalScrollToTopRegistry.current
    val scrollBars = LocalScrollBars.current
    if (tabState != null) {
        val scope = rememberCoroutineScope()
        val atTop by remember(lazyListState) {
            derivedStateOf {
                lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0
            }
        }
        val scrollToStart: () -> Unit =
            remember(lazyListState, scope, scrollBars) {
                {
                    scrollBars?.show()
                    val custom = onScrollToTopState
                    if (custom != null) {
                        custom.invoke()
                    } else {
                        scope.launch {
                            if (lazyListState.firstVisibleItemIndex > 20) {
                                lazyListState.scrollToItem(0)
                            } else {
                                lazyListState.animateScrollToItem(0)
                            }
                        }
                    }
                }
            }
        val callback: () -> Unit =
            remember(lazyListState, scrollToStart) {
                {
                    if (canRefreshAtTopState && atTop) {
                        onRefreshState.invoke()
                    } else {
                        scrollToStart()
                    }
                }
            }
        DisposableEffect(tabState, callback, lazyListState) {
            tabState.registerCallback(callback)
            onDispose {
                tabState.unregisterCallback(callback)
            }
        }
        val fabCompanion = LocalFabCompanion.current
        val resumed =
            LocalLifecycleOwner.current.lifecycle
                .currentStateAsState()
                .value
                .isAtLeast(Lifecycle.State.RESUMED)
        if (fabCompanion != null && resumed) {
            val label = stringResource(R.string.kagari_scroll_to_start)
            val showStartButton = !(atTop && canRefreshAtTop)
            val request =
                remember(showStartButton, startIcon, label, scrollToStart) {
                    if (showStartButton) {
                        FabCompanionRequest(icon = startIcon, contentDescription = label, onClick = scrollToStart)
                    } else {
                        null
                    }
                }
            SideEffect {
                fabCompanion.request = request
            }
            DisposableEffect(fabCompanion) {
                onDispose {
                    fabCompanion.request = null
                }
            }
        }
    }
}
