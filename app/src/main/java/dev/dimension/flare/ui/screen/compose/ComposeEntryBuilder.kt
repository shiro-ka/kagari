package dev.dimension.flare.ui.screen.compose

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.presenter.compose.ComposeStatus
import dev.dimension.flare.ui.route.KagariComposeDraftBoxRoute
import dev.dimension.flare.ui.route.Route

@OptIn(ExperimentalSharedTransitionApi::class)
internal fun EntryProviderScope<NavKey>.composeEntryBuilder(
    navigate: (Route) -> Unit,
    onBack: () -> Unit,
    fullScreen: Boolean,
) {
    val composeMetadata: Map<String, Any> =
        if (fullScreen) {
            emptyMap()
        } else {
            DialogSceneStrategy.dialog(
                dialogProperties = DialogProperties(
                    dismissOnClickOutside = false,
                ),
            )
        }
    entry<Route.Compose.New>(
        metadata = composeMetadata
    ) {
        ComposeScreen(
            onBack = onBack,
            fullScreen = fullScreen,
            accountType = null,
            onOpenDraftBox = {
                navigate(KagariComposeDraftBoxRoute)
            },
        )
    }

    kagariComposeEntryBuilder(navigate, onBack, fullScreen, composeMetadata)

    entry<Route.Compose.Draft>(
        metadata = composeMetadata
    ) { args ->
        ComposeScreen(
            onBack = onBack,
            fullScreen = fullScreen,
            accountType = null,
            draftGroupId = args.draftGroupId,
            onOpenDraftBox = {
                navigate(KagariComposeDraftBoxRoute)
            },
        )
    }

    entry<Route.Compose.Reply>(
        metadata = composeMetadata
    ) { args ->
        ComposeScreen(
            onBack = onBack,
            fullScreen = fullScreen,
            status = ComposeStatus.Reply(args.statusKey),
            accountType = AccountType.Specific(accountKey = args.accountKey),
            onOpenDraftBox = {
                navigate(KagariComposeDraftBoxRoute)
            },
        )
    }

    entry<Route.Compose.Quote>(
        metadata = composeMetadata
    ) { args ->
        ComposeScreen(
            onBack = onBack,
            fullScreen = fullScreen,
            status = ComposeStatus.Quote(args.statusKey),
            accountType = AccountType.Specific(accountKey = args.accountKey),
            onOpenDraftBox = {
                navigate(KagariComposeDraftBoxRoute)
            },
        )
    }

    entry<Route.Compose.VVOReplyComment>(
        metadata = composeMetadata
    ) { args ->
        ComposeScreen(
            onBack = onBack,
            fullScreen = fullScreen,
            accountType = AccountType.Specific(accountKey = args.accountKey),
            status = ComposeStatus.VVOComment(args.replyTo, args.rootId),
            onOpenDraftBox = {
                navigate(KagariComposeDraftBoxRoute)
            },
        )
    }

    entry<Route.DraftBox> {
        DraftBoxScreen(
            onBack = onBack,
            onEdit = { draftGroupId ->
                navigate(Route.Compose.Draft(draftGroupId = draftGroupId))
            },
        )
    }
}
