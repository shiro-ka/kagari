package dev.dimension.flare.ui.route

import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.DeeplinkEvent

public fun DeeplinkRoute.toWebPath(): String? =
    when (this) {
        is DeeplinkRoute.Status.Detail -> {
            "/${accountType.toWebAccountSegment()}/status/${statusKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Gallery.Detail -> {
            "/${accountType.toWebAccountSegment()}/status/${statusKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Status.AddReaction -> {
            "/action/react?account=${accountType.toWebAccountSegment()}&status=${statusKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Media.Image -> {
            "/action/image?url=${uri.toWebPathSegment()}"
        }

        is DeeplinkRoute.DeepLinkAccountPicker -> {
            "/action/link-picker?url=${originalUrl.toWebPathSegment()}"
        }

        is DeeplinkRoute.AllLists -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/lists"
        }

        is DeeplinkRoute.Misskey.AllAntennas -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/antennas"
        }

        is DeeplinkRoute.Misskey.AllChannels -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/channels"
        }

        is DeeplinkRoute.Bluesky.AllFeeds -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/feeds"
        }

        is KagariFeedRoute -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/feeds/${uri.toWebPathSegment()}"
        }

        is KagariLabelerRoute -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/labeler/${labelerDid.toWebPathSegment()}"
        }

        is KagariModListRoute -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/modlist/${uri.toWebPathSegment()}"
        }

        is KagariStarterPackRoute -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/starter-pack/${uri.toWebPathSegment()}"
        }

        is KagariSendViaChatRoute -> {
            statusActionPath(
                "send-via-chat",
                AccountType.Specific(accountKey),
                null,
                "uri" to uri.toWebPathSegment(),
                "cid" to cid.toWebPathSegment(),
            )
        }

        is KagariListRoute -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/lists/${uri.toWebPathSegment()}"
        }

        is DeeplinkRoute.AllDirectMessages -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/dm"
        }

        is DeeplinkRoute.DirectMessage -> {
            "/${AccountType.Specific(accountKey).toWebAccountSegment()}/dm/to/${userKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Profile.User -> {
            "/${accountType.toWebAccountSegment()}/profile/${userKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Profile.UserNameWithHost -> {
            "/${accountType.toWebAccountSegment()}/profile/by-handle/${host.toWebPathSegment()}/${userName.toWebPathSegment()}"
        }

        is DeeplinkRoute.Search -> {
            "/search?account=${accountType.toWebAccountSegment()}&q=${query.toWebPathSegment()}"
        }

        DeeplinkRoute.Compose.New -> {
            "/compose"
        }

        is DeeplinkRoute.Compose.Quote -> {
            "/compose?account=${accountKey.toWebPathSegment()}&type=quote&status=${statusKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Compose.Reply -> {
            "/compose?account=${accountKey.toWebPathSegment()}&type=reply&status=${statusKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Compose.VVOReplyComment -> {
            "/compose?account=${accountKey.toWebPathSegment()}&type=reply&status=${replyTo.toWebPathSegment()}&rootId=${rootId.toWebPathSegment()}"
        }

        is DeeplinkRoute.Status.DeleteConfirm -> {
            "/action/delete?account=${accountType.toWebAccountSegment()}&status=${statusKey.toWebPathSegment()}"
        }

        is DeeplinkRoute.Status.ShareSheet -> {
            buildString {
                append("/action/share?url=${shareUrl.toWebPathSegment()}")
                fxShareUrl?.let { append("&fx=${it.toWebPathSegment()}") }
                fixvxShareUrl?.let { append("&fixvx=${it.toWebPathSegment()}") }
            }
        }

        is DeeplinkRoute.BlockUser -> {
            accountKey?.let { userActionPath("block", it, userKey) }
        }

        is DeeplinkRoute.UnblockUser -> {
            accountKey?.let { userActionPath("unblock", it, userKey) }
        }

        is DeeplinkRoute.MuteUser -> {
            accountKey?.let { userActionPath("mute", it, userKey) }
        }

        is DeeplinkRoute.UnmuteUser -> {
            accountKey?.let { userActionPath("unmute", it, userKey) }
        }

        is DeeplinkRoute.ReportUser -> {
            accountKey?.let { userActionPath("report-user", it, userKey) }
        }

        is DeeplinkRoute.Status.BlueskyReport -> {
            statusActionPath("report", accountType, statusKey)
        }

        is DeeplinkRoute.Status.MastodonReport -> {
            statusActionPath("mastodon-report", accountType, statusKey, "user" to userKey.toWebPathSegment())
        }

        is DeeplinkRoute.Status.MisskeyReport -> {
            statusActionPath("misskey-report", accountType, statusKey, "user" to userKey.toWebPathSegment())
        }

        is KagariInteractionGateRoute -> {
            statusActionPath("gate", accountType, statusKey)
        }

        is KagariHideReplyRoute -> {
            statusActionPath("hide-reply", accountType, statusKey, "hide" to hide?.toString())
        }

        is KagariPinPostRoute -> {
            statusActionPath("pin", accountType, statusKey, "pin" to pin.toString())
        }

        is KagariMuteThreadRoute -> {
            statusActionPath(
                "mute-thread",
                accountType,
                statusKey,
                "root" to rootUri.toWebPathSegment(),
                "mute" to mute.toString(),
            )
        }

        is KagariDetachQuoteRoute -> {
            statusActionPath(
                "detach-quote",
                accountType,
                statusKey,
                "quoted" to quotedUri.toWebPathSegment(),
                "detach" to detach.toString(),
            )
        }

        is KagariPostEditRoute -> {
            statusActionPath("post-edit", accountType, statusKey)
        }

        is KagariPostVersionsRoute -> {
            statusActionPath("post-versions", accountType, statusKey)
        }

        is KagariPixivBookmarkRoute -> {
            statusActionPath("pixiv-bookmark", accountType, statusKey)
        }

        is KagariFeedFeedbackRoute -> {
            statusActionPath(
                "feed-feedback",
                accountType,
                statusKey,
                "feed" to feedUri.toWebPathSegment(),
                "service" to feedServiceDid.toWebPathSegment(),
                "context" to feedContext?.toWebPathSegment(),
                "req" to reqId?.toWebPathSegment(),
                "more" to more.toString(),
            )
        }

        else -> {
            null
        }
    }

public fun ClickEvent.isWebSupported(): Boolean =
    when (this) {
        ClickEvent.Noop -> {
            true
        }

        is ClickEvent.Deeplink -> {
            when {
                DeeplinkEvent.isDeeplinkEvent(url) -> true
                DeeplinkRoute.isDeeplink(url) -> DeeplinkRoute.parse(url)?.isWebSupported() ?: false
                else -> true
            }
        }
    }

public fun DeeplinkRoute.isWebSupported(): Boolean = toWebPath() != null || toWebLink() != null

public fun DeeplinkRoute.toWebLink(): String? =
    when (this) {
        is DeeplinkRoute.OpenLinkDirectly -> url
        is DeeplinkRoute.Rss.Detail -> url
        else -> null
    }

private fun statusActionPath(
    action: String,
    accountType: AccountType,
    statusKey: MicroBlogKey?,
    vararg extras: Pair<String, String?>,
): String =
    buildString {
        append("/action/$action?account=${accountType.toWebAccountSegment()}")
        statusKey?.let { append("&status=${it.toWebPathSegment()}") }
        extras.forEach { (name, value) ->
            value?.let { append("&$name=$it") }
        }
    }

private fun userActionPath(
    action: String,
    accountKey: MicroBlogKey,
    userKey: MicroBlogKey,
): String = "/action/$action?account=${accountKey.toWebPathSegment()}&user=${userKey.toWebPathSegment()}"

private fun AccountType.toWebAccountSegment(): String =
    when (this) {
        is AccountType.Specific -> accountKey.toWebPathSegment()
        AccountType.Guest -> "guest"
        is AccountType.GuestHost -> "guest@$host".toWebPathSegment()
    }

private fun MicroBlogKey.toWebPathSegment(): String = toString().toWebPathSegment()

private fun String.toWebPathSegment(): String =
    buildString {
        for (byte in encodeToByteArray()) {
            val value = byte.toInt() and 0xff
            val char = value.toChar()
            if (char.isWebPathSegmentSafe()) {
                append(char)
            } else {
                append('%')
                append(value.toString(16).uppercase().padStart(2, '0'))
            }
        }
    }

private fun Char.isWebPathSegmentSafe(): Boolean =
    this in 'a'..'z' ||
        this in 'A'..'Z' ||
        this in '0'..'9' ||
        this == '-' ||
        this == '_' ||
        this == '.' ||
        this == '~' ||
        this == '@'
