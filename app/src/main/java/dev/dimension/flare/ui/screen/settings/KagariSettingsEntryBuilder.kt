package dev.dimension.flare.ui.screen.settings

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.dimension.flare.ui.route.KagariFrameSettingsRoute
import dev.dimension.flare.ui.route.KagariLabelerScreenRoute
import dev.dimension.flare.ui.route.KagariModerationListRoute
import dev.dimension.flare.ui.route.KagariModerationRoute
import dev.dimension.flare.ui.route.KagariMuteWordsRoute
import dev.dimension.flare.ui.route.KagariPostSettingsRoute
import dev.dimension.flare.ui.route.KagariNotificationSettingsRoute
import dev.dimension.flare.ui.route.KagariReactionSettingsRoute
import dev.dimension.flare.ui.route.KagariTimelineSettingsRoute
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

    entry<KagariFrameSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariFrameSettingsScreen(onBack = onBack)
    }

    entry<KagariTimelineSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariTimelineSettingsScreen(onBack = onBack)
    }

    entry<KagariPostSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariPostSettingsScreen(
            onBack = onBack,
            toPostActionLayout = { navigate(Route.Settings.PostActionLayout) },
        )
    }

    entry<KagariReactionSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariReactionSettingsScreen(onBack = onBack)
    }

    entry<KagariNotificationSettingsRoute>(
        metadata = ListDetailSceneStrategy.detailPane(sceneKey = "Settings"),
    ) {
        KagariNotificationSettingsScreen(onBack = onBack)
    }
}
