package dev.dimension.flare.ui.screen.status

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.component.BottomSheetSceneStrategy
import dev.dimension.flare.ui.route.KagariDetachQuoteDialogRoute
import dev.dimension.flare.ui.route.KagariFeedFeedbackDialogRoute
import dev.dimension.flare.ui.route.KagariHashtagMenuSheetRoute
import dev.dimension.flare.ui.route.KagariHideReplyDialogRoute
import dev.dimension.flare.ui.route.KagariInteractionGateDialogRoute
import dev.dimension.flare.ui.route.KagariModListScreenRoute
import dev.dimension.flare.ui.route.KagariMuteThreadDialogRoute
import dev.dimension.flare.ui.route.KagariPinPostDialogRoute
import dev.dimension.flare.ui.route.KagariPixivBookmarkSheetRoute
import dev.dimension.flare.ui.route.KagariPostEditSheetRoute
import dev.dimension.flare.ui.route.KagariPostVersionsSheetRoute
import dev.dimension.flare.ui.route.KagariProfileEditScreenRoute
import dev.dimension.flare.ui.route.KagariStarterPackScreenRoute
import dev.dimension.flare.ui.route.KagariVerificationDialogRoute
import dev.dimension.flare.ui.route.Route
import dev.dimension.flare.ui.screen.home.KagariHashtagMenuSheet
import dev.dimension.flare.ui.screen.profile.KagariModListScreen
import dev.dimension.flare.ui.screen.profile.KagariProfileEditScreen
import dev.dimension.flare.ui.screen.profile.KagariStarterPackScreen
import dev.dimension.flare.ui.screen.profile.KagariVerificationDialog
import dev.dimension.flare.ui.screen.status.action.KagariDetachQuoteDialog
import dev.dimension.flare.ui.screen.status.action.KagariFeedFeedbackAction
import dev.dimension.flare.ui.screen.status.action.KagariHideReplyDialog
import dev.dimension.flare.ui.screen.status.action.KagariInteractionGateDialog
import dev.dimension.flare.ui.screen.status.action.KagariMuteThreadAction
import dev.dimension.flare.ui.screen.status.action.KagariPinPostAction
import dev.dimension.flare.ui.screen.status.action.KagariPixivBookmarkSheet
import dev.dimension.flare.ui.screen.status.action.KagariPostEditSheet
import dev.dimension.flare.ui.screen.status.action.KagariPostVersionsSheet

@OptIn(ExperimentalMaterial3Api::class)
internal fun EntryProviderScope<NavKey>.kagariEntryBuilder(
    navigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    entry<KagariPostEditSheetRoute>(
        metadata = BottomSheetSceneStrategy.bottomSheet(expandFully = true),
    ) { args ->
        KagariPostEditSheet(
            statusKey = args.statusKey,
            accountType = args.accountType,
            onBack = onBack,
        )
    }
    entry<KagariPostVersionsSheetRoute>(
        metadata = BottomSheetSceneStrategy.bottomSheet(),
    ) { args ->
        KagariPostVersionsSheet(
            statusKey = args.statusKey,
            accountType = args.accountType,
        )
    }
    entry<KagariPixivBookmarkSheetRoute>(
        metadata = BottomSheetSceneStrategy.bottomSheet(expandFully = true),
    ) { args ->
        KagariPixivBookmarkSheet(
            statusKey = args.statusKey,
            accountType = args.accountType,
            onBack = onBack,
        )
    }
    entry<KagariHashtagMenuSheetRoute>(
        metadata = BottomSheetSceneStrategy.bottomSheet(),
    ) { args ->
        KagariHashtagMenuSheet(
            tag = args.tag,
            onBack = onBack,
            navigate = navigate,
        )
    }
    entry<KagariInteractionGateDialogRoute>(
        metadata = DialogSceneStrategy.dialog(),
    ) { args ->
        KagariInteractionGateDialog(
            statusKey = args.statusKey,
            accountType = args.accountType,
            onBack = onBack,
        )
    }
    entry<KagariHideReplyDialogRoute>(
        metadata = DialogSceneStrategy.dialog(),
    ) { args ->
        KagariHideReplyDialog(
            statusKey = args.statusKey,
            accountType = args.accountType,
            hide = args.hide,
            onBack = onBack,
        )
    }
    entry<KagariPinPostDialogRoute>(
        metadata = DialogSceneStrategy.dialog(),
    ) { args ->
        KagariPinPostAction(
            statusKey = args.statusKey,
            accountType = args.accountType,
            pin = args.pin,
            onBack = onBack,
        )
    }
    entry<KagariMuteThreadDialogRoute>(
        metadata = DialogSceneStrategy.dialog(),
    ) { args ->
        KagariMuteThreadAction(
            statusKey = args.statusKey,
            accountType = args.accountType,
            rootUri = args.rootUri,
            mute = args.mute,
            onBack = onBack,
        )
    }
    entry<KagariFeedFeedbackDialogRoute>(
        metadata = DialogSceneStrategy.dialog(),
    ) { args ->
        KagariFeedFeedbackAction(
            statusKey = args.statusKey,
            accountType = args.accountType,
            feedUri = args.feedUri,
            feedServiceDid = args.feedServiceDid,
            feedContext = args.feedContext,
            reqId = args.reqId,
            more = args.more,
            onBack = onBack,
        )
    }
    entry<KagariVerificationDialogRoute>(
        metadata = DialogSceneStrategy.dialog(),
    ) { args ->
        KagariVerificationDialog(
            accountType = args.accountType,
            userKey = args.userKey,
            onBack = onBack,
        )
    }
    entry<KagariDetachQuoteDialogRoute>(
        metadata = DialogSceneStrategy.dialog(),
    ) { args ->
        KagariDetachQuoteDialog(
            statusKey = args.statusKey,
            accountType = args.accountType,
            quotedUri = args.quotedUri,
            detach = args.detach,
            onBack = onBack,
        )
    }
    entry<KagariProfileEditScreenRoute> { args ->
        KagariProfileEditScreen(
            accountKey = args.accountKey,
            platform = args.platform,
            onBack = onBack,
        )
    }
    entry<KagariModListScreenRoute> { args ->
        KagariModListScreen(
            accountKey = args.accountKey,
            uri = args.uri,
            onBack = onBack,
            onEditMembers = { listUri ->
                navigate(Route.Lists.EditMember(AccountType.Specific(args.accountKey), listUri))
            },
        )
    }
    entry<KagariStarterPackScreenRoute> { args ->
        KagariStarterPackScreen(
            accountKey = args.accountKey,
            uri = args.uri,
            onBack = onBack,
            onEditMembers = { listUri ->
                navigate(Route.Lists.EditMember(AccountType.Specific(args.accountKey), listUri))
            },
        )
    }
}
