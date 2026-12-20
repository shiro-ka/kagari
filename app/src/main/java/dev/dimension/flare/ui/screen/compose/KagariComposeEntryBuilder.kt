package dev.dimension.flare.ui.screen.compose

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.dimension.flare.ui.route.KagariComposeWithTextRoute
import dev.dimension.flare.ui.route.Route

internal fun EntryProviderScope<NavKey>.kagariComposeEntryBuilder(
    navigate: (Route) -> Unit,
    onBack: () -> Unit,
    fullScreen: Boolean,
    composeMetadata: Map<String, Any>,
) {
    entry<KagariComposeWithTextRoute>(
        metadata = composeMetadata,
    ) { args ->
        ComposeScreen(
            onBack = onBack,
            fullScreen = fullScreen,
            accountType = null,
            initialText = args.text,
            onOpenDraftBox = {
                navigate(Route.DraftBox)
            },
        )
    }
}
