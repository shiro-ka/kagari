package dev.dimension.flare.ui.screen.settings

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.dimension.flare.ui.route.KagariAiAgentSettingsRoute
import dev.dimension.flare.ui.route.KagariButtonSettingsRoute
import dev.dimension.flare.ui.route.KagariHideSettingsRoute
import dev.dimension.flare.ui.route.KagariHomeSettingsRoute
import dev.dimension.flare.ui.route.KagariImageTranslationSettingsRoute
import dev.dimension.flare.ui.route.KagariLabelerScreenRoute
import dev.dimension.flare.ui.route.KagariLinkSettingsRoute
import dev.dimension.flare.ui.route.KagariModerationListRoute
import dev.dimension.flare.ui.route.KagariModerationRoute
import dev.dimension.flare.ui.route.KagariMuteWordsRoute
import dev.dimension.flare.ui.route.KagariMxgaSettingsRoute
import dev.dimension.flare.ui.route.KagariNetworkSettingsRoute
import dev.dimension.flare.ui.route.KagariNotificationSettingsRoute
import dev.dimension.flare.ui.route.KagariPostSettingsRoute
import dev.dimension.flare.ui.route.Route

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun EntryProviderScope<NavKey>.kagariSettingsEntryBuilder(
    navigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    entry<KagariMuteWordsRoute>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) { args ->
        KagariMuteWordsScreen(
            accountKey = args.accountKey,
            onBack = onBack,
        )
    }

    entry<KagariModerationRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) { args ->
        KagariModerationScreen(
            accountKey = args.accountKey,
            section = args.section,
            onBack = onBack,
            toModerationList = { kind -> navigate(KagariModerationListRoute(args.accountKey, kind)) },
            toMuteWords = { navigate(KagariMuteWordsRoute(args.accountKey)) },
            toLabeler = { did -> navigate(KagariLabelerScreenRoute(args.accountKey, did)) },
        )
    }

    entry<KagariLabelerScreenRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) { args ->
        KagariLabelerScreen(
            accountKey = args.accountKey,
            labelerDid = args.labelerDid,
            onBack = onBack,
        )
    }

    entry<KagariModerationListRoute>(
        metadata =
            ListDetailSceneStrategy.detailPane(
                sceneKey = "Settings",
            ),
    ) { args ->
        KagariModerationListScreen(
            accountKey = args.accountKey,
            kind = args.kind,
            onBack = onBack,
        )
    }

    entry<KagariHomeSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariHomeSettingsScreen(onBack = onBack)
    }

    entry<KagariPostSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariPostSettingsScreen(onBack = onBack)
    }

    entry<KagariButtonSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariButtonSettingsScreen(
            onBack = onBack,
            toPostActionLayout = { navigate(Route.Settings.PostActionLayout) },
        )
    }

    entry<KagariLinkSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariLinkSettingsScreen(
            onBack = onBack,
            toLinkOpenDefaults = { navigate(Route.Settings.LinkOpenDefaults) },
        )
    }

    entry<KagariHideSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariHideSettingsScreen(
            onBack = onBack,
            toLocalFilter = { navigate(Route.Settings.LocalFilter) },
            toMxga = { navigate(KagariMxgaSettingsRoute) },
            toModeration = { accountKey, section -> navigate(KagariModerationRoute(accountKey, section)) },
        )
    }

    entry<KagariMxgaSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariMxgaSettingsScreen(onBack = onBack)
    }

    entry<KagariImageTranslationSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariImageTranslationSettingsScreen(onBack = onBack)
    }

    entry<KagariAiAgentSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        AiConfigScreen(onBack = onBack, agentConfig = true)
    }

    entry<KagariNetworkSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariNetworkSettingsScreen(
            onBack = onBack,
            toProxy = { navigate(Route.Settings.Proxy) },
            toPlugins = { navigate(Route.Settings.Plugins) },
        )
    }

    entry<KagariNotificationSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariNotificationSettingsScreen(onBack = onBack)
    }
}
