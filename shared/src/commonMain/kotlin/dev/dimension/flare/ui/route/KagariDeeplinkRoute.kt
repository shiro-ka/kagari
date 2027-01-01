package dev.dimension.flare.ui.route

import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.DeeplinkEvent
import dev.dimension.flare.ui.model.KagariProfileEditPlatform
import kotlinx.serialization.Serializable

public sealed interface KagariDeeplink

@Serializable
public data class KagariInteractionGateRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariHideReplyRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
    val hide: Boolean? = null,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariPinPostRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
    val pin: Boolean,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariMuteThreadRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
    val rootUri: String,
    val mute: Boolean,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariVerificationRoute(
    val accountKey: MicroBlogKey,
    val userKey: MicroBlogKey,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariDetachQuoteRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
    val quotedUri: String,
    val detach: Boolean,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariProfileEditRoute(
    val accountKey: MicroBlogKey,
    val platform: KagariProfileEditPlatform,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariFeedRoute(
    val accountKey: MicroBlogKey,
    val uri: String,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariListRoute(
    val accountKey: MicroBlogKey,
    val uri: String,
    val title: String,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariStarterPackRoute(
    val accountKey: MicroBlogKey,
    val uri: String,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariSendViaChatRoute(
    val accountKey: MicroBlogKey,
    val uri: String,
    val cid: String,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariPostEditRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariPostVersionsRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariPixivBookmarkRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariFeedFeedbackRoute(
    val statusKey: MicroBlogKey,
    val accountType: AccountType,
    val feedUri: String,
    val feedServiceDid: String,
    val feedContext: String?,
    val reqId: String?,
    val more: Boolean,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariLabelerRoute(
    val accountKey: MicroBlogKey,
    val labelerDid: String,
) : DeeplinkRoute.Status(),
    KagariDeeplink

@Serializable
public data class KagariModListRoute(
    val accountKey: MicroBlogKey,
    val uri: String,
) : DeeplinkRoute.Status(),
    KagariDeeplink

public fun String.isKagariInAppOnlyDeeplink(): Boolean =
    DeeplinkEvent.isDeeplinkEvent(this) ||
        (
            DeeplinkRoute.isDeeplink(this) &&
                when (DeeplinkRoute.parse(this)) {
                    is KagariPinPostRoute, is KagariMuteThreadRoute, is KagariFeedFeedbackRoute -> true
                    else -> false
                }
        )
