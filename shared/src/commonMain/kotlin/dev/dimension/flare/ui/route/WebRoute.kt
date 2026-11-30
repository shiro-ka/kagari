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

public fun DeeplinkRoute.isWebSupported(): Boolean = this is DeeplinkRoute.OpenLinkDirectly || toWebPath() != null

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
