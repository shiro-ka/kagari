package dev.dimension.flare.ui.screen.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.dimension.flare.ui.route.KagariComposeDraftBoxRoute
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
                navigate(KagariComposeDraftBoxRoute)
            },
        )
    }

    entry<KagariComposeDraftBoxRoute>(
        metadata = composeMetadata,
    ) {
        Box(modifier = if (fullScreen) Modifier else Modifier.clip(MaterialTheme.shapes.large)) {
            DraftBoxScreen(
                onBack = onBack,
                onEdit = { draftGroupId ->
                    navigate(Route.Compose.Draft(draftGroupId = draftGroupId))
                },
            )
        }
    }
}
