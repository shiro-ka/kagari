package dev.dimension.flare.ui.screen.settings

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import dev.dimension.flare.ui.route.KagariAiAgentSettingsRoute
import dev.dimension.flare.ui.route.KagariButtonSettingsRoute
import dev.dimension.flare.ui.route.KagariHideSettingsRoute
import dev.dimension.flare.ui.route.KagariHomeSettingsRoute
import dev.dimension.flare.ui.route.KagariImageTranslationSettingsRoute
import dev.dimension.flare.ui.route.KagariLinkSettingsRoute
import dev.dimension.flare.ui.route.KagariNetworkSettingsRoute
import dev.dimension.flare.ui.route.KagariNotificationSettingsRoute
import dev.dimension.flare.ui.route.KagariPostSettingsRoute
import dev.dimension.flare.ui.route.Route
import dev.dimension.flare.ui.screen.agent.AgentChatHistoryScreen
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun EntryProviderScope<NavKey>.settingsSelectEntryBuilder(
    navigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    entry<Route.Settings.Main>(
        metadata =
            ListDetailSceneStrategy.listPane(
                sceneKey = "Settings",
                detailPlaceholder = {
                    SettingsDetailPlaceholder()
                },
            ),
    ) {
        SettingsScreen(
            toAccounts = { navigate(Route.Settings.Accounts) },
            toNotifications = { navigate(KagariNotificationSettingsRoute) },
            toLook = { navigate(Route.Settings.AppearanceTheme) },
            toHome = { navigate(KagariHomeSettingsRoute) },
            toPost = { navigate(KagariPostSettingsRoute) },
            toButtons = { navigate(KagariButtonSettingsRoute) },
            toMedia = { navigate(Route.Settings.AppearanceMedia) },
            toHide = { navigate(KagariHideSettingsRoute) },
            toLinks = { navigate(KagariLinkSettingsRoute) },
            toAi = { navigate(Route.Settings.TranslationConfig) },
            toData = { navigate(Route.Settings.Storage) },
            toNetwork = { navigate(KagariNetworkSettingsRoute) },
            toAbout = { navigate(Route.Settings.About) },
            toColorSpace = { navigate(Route.Settings.ColorSpace) },
            onBack = onBack,
        )
    }

    entry<Route.Settings.Proxy>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        ProxySettingsScreen(onBack = onBack)
    }

    entry<Route.Settings.Accounts>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AccountsScreen(
            onBack = onBack,
            toLogin = {
                navigate(Route.ServiceSelect.Selection)
            },
            toRelogin = {
                navigate(Route.ServiceSelect.Relogin(it))
            },
            toNostrRelays = {
                navigate(Route.Settings.NostrRelays(it))
            },
            toPlugins = {
                navigate(Route.Settings.Plugins)
            },
        )
    }

    entry<Route.Settings.Plugins>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        AndroidPluginManagementScreen(
            onBack = onBack,
            onSettings = { navigate(Route.Settings.PluginSettings(it)) },
            onExtensions = { navigate(Route.Settings.PluginExtensions(it)) },
            onOpenMarketplace = { navigate(Route.Settings.PluginMarketplace) },
            onCreateWithAI = {
                navigate(Route.AgentChat("generic-chat:${Clock.System.now().toEpochMilliseconds()}", null))
            },
        )
    }

    entry<Route.Settings.PluginExtensions>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        PluginExtensionScreen(pluginId = it.pluginId, onBack = onBack, onLogin = { navigate(Route.ServiceSelect.Selection) })
    }

    entry<Route.Settings.PluginSettings>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        PluginSettingsScreen(pluginId = it.pluginId, onBack = onBack)
    }

    entry<Route.Settings.PluginMarketplace>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        AndroidPluginManagementScreen(
            onBack = onBack,
            onSettings = { navigate(Route.Settings.PluginSettings(it)) },
            onExtensions = { navigate(Route.Settings.PluginExtensions(it)) },
            marketplace = true,
        )
    }

    entry<Route.Settings.AppearanceTheme>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AppearanceThemeScreen(
            onBack = onBack,
            toColorPicker = {
                navigate(Route.Settings.ColorPicker)
            },
        )
    }

    entry<Route.Settings.AppearanceLayout>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AppearanceLayoutScreen(
            onBack = onBack,
            toPostActionLayout = {
                navigate(Route.Settings.PostActionLayout)
            },
        )
    }

    entry<Route.Settings.PostActionLayout>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        PostActionLayoutScreen(
            onBack = onBack,
        )
    }

    entry<Route.Settings.AppearanceDisplay>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AppearanceDisplayScreen(
            onBack = onBack,
        )
    }

    entry<Route.Settings.AppearanceMedia>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AppearanceMediaScreen(
            onBack = onBack,
        )
    }

    entry<Route.Settings.LinkOpenDefaults>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        LinkOpenDefaultsScreen(
            onBack = onBack,
        )
    }

    entry<Route.Settings.Storage>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        StorageScreen(
            onBack = onBack,
            toAppLog = {
                navigate(Route.Settings.AppLogging)
            },
        )
    }

    entry<Route.Settings.About>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        KagariAboutScreen(
            onBack = onBack,
        )
    }

    entry<Route.Settings.LocalFilter>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        LocalFilterScreen(
            onBack = onBack,
            edit = { keyword ->
                navigate(Route.Settings.LocalFilterEdit(keyword))
            },
            add = {
                navigate(Route.Settings.LocalFilterEdit(null))
            },
        )
    }

    entry<Route.Settings.LocalHistory>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        LocalCacheSearchScreen(
            onBack = onBack,
            onAskAiClick = { query, target ->
                navigate(
                    Route.LocalHistoryAgent(
                        conversationId = "local-history:${Clock.System.now().toEpochMilliseconds()}",
                        query = query,
                        target = target,
                    ),
                )
            },
        )
    }

    entry<Route.Settings.AgentHistory>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AgentChatHistoryScreen(
            onBack = onBack,
            onConversationClick = { conversationId ->
                navigate(Route.AgentChat(conversationId = conversationId))
            },
            onNewConversationClick = {
                navigate(
                    Route.AgentChat(
                        conversationId = "generic-chat:${Clock.System.now().toEpochMilliseconds()}",
                    ),
                )
            },
        )
    }

    entry<Route.Settings.AiConfig>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AiConfigScreen(
            onBack = onBack,
        )
    }

    entry<Route.Settings.TranslationConfig>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        TranslationConfigScreen(
            onBack = onBack,
            toImageTranslation = { navigate(KagariImageTranslationSettingsRoute) },
            toAiServer = { navigate(Route.Settings.AiConfig) },
            toAiAgent = { navigate(KagariAiAgentSettingsRoute) },
        )
    }

    entry<Route.Settings.ColorPicker>(
        metadata = DialogSceneStrategy.dialog(),
    ) {
        ColorPickerDialog(
            onBack = onBack,
        )
    }

    entry<Route.Settings.AppLogging>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) {
        AppLoggingScreen(
            onBack = onBack,
        )
    }

    entry<Route.Settings.NostrRelays>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) { args ->
        NostrRelaysScreen(
            accountKey = args.accountKey,
            onBack = onBack,
        )
    }

    entry<Route.Settings.LocalFilterEdit>(
        metadata =
            ListDetailSceneStrategy.extraPane(
                sceneKey = "Settings",
            ),
    ) { args ->
        LocalFilterEditDialog(
            keyword = args.keyword,
            onBack = onBack,
        )
    }

    entry<Route.Settings.ColorSpace>(
        metadata =
            ListDetailSceneStrategy.extraPane(
                sceneKey = "Settings",
            ),
    ) { args ->
        ColorSpaceScreen(
            onBack = onBack,
        )
    }
}
