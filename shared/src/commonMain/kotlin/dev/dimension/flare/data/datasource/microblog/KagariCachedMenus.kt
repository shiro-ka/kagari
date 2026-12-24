package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.cache.connect
import dev.dimension.flare.data.database.cache.model.DbStatus
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.DbAccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.withPixivFollowState
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.KagariMuteThreadRoute
import dev.dimension.flare.ui.route.KagariPinPostRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
public fun kagariPinPostItem(
    statusKey: MicroBlogKey,
    accountType: AccountType,
    pin: Boolean,
): ActionMenu.Item =
    ActionMenu.Item(
        icon = UiIcon.KagariPin,
        text =
            ActionMenu.Item.Text.Localized(
                type =
                    if (pin) {
                        ActionMenu.Item.Text.Localized.Type.KagariPinPost
                    } else {
                        ActionMenu.Item.Text.Localized.Type.KagariUnpinPost
                    },
            ),
        clickEvent = ClickEvent.Deeplink(KagariPinPostRoute(statusKey = statusKey, accountType = accountType, pin = pin)),
    )

@HiddenFromObjC
public fun kagariMuteThreadItem(
    statusKey: MicroBlogKey,
    accountType: AccountType,
    rootUri: String,
    mute: Boolean,
): ActionMenu.Item =
    ActionMenu.Item(
        icon = if (mute) UiIcon.KagariMuteThread else UiIcon.KagariUnmuteThread,
        text =
            ActionMenu.Item.Text.Localized(
                type =
                    if (mute) {
                        ActionMenu.Item.Text.Localized.Type.KagariMuteThread
                    } else {
                        ActionMenu.Item.Text.Localized.Type.KagariUnmuteThread
                    },
            ),
        clickEvent =
            ClickEvent.Deeplink(
                KagariMuteThreadRoute(statusKey = statusKey, accountType = accountType, rootUri = rootUri, mute = mute),
            ),
    )

private val kagariPinTypes =
    setOf(ActionMenu.Item.Text.Localized.Type.KagariPinPost, ActionMenu.Item.Text.Localized.Type.KagariUnpinPost)

private val kagariMuteThreadTypes =
    setOf(ActionMenu.Item.Text.Localized.Type.KagariMuteThread, ActionMenu.Item.Text.Localized.Type.KagariUnmuteThread)

private fun ActionMenu.Item.kagariRouteIf(types: Set<ActionMenu.Item.Text.Localized.Type>): DeeplinkRoute? {
    val type = (text as? ActionMenu.Item.Text.Localized)?.type ?: return null
    if (type !in types) return null
    val url = (clickEvent as? ClickEvent.Deeplink)?.url ?: return null
    return DeeplinkRoute.parse(url)
}

internal fun List<ActionMenu>.kagariMapItems(transform: (ActionMenu.Item) -> ActionMenu.Item): ImmutableList<ActionMenu> {
    val seen = mutableSetOf<ActionMenu.Item>()
    return mapNotNull { menu ->
        when (menu) {
            is ActionMenu.Item -> {
                transform(menu).takeIf { seen.add(it) }
            }

            is ActionMenu.Group -> {
                menu.copy(actions = menu.actions.kagariMapItems(transform))
            }

            else -> {
                menu
            }
        }
    }.toPersistentList()
}

@HiddenFromObjC
public fun List<ActionMenu>.kagariWithPinned(
    statusKey: MicroBlogKey,
    pinned: Boolean,
): ImmutableList<ActionMenu> =
    kagariMapItems { item ->
        val route = item.kagariRouteIf(kagariPinTypes) as? KagariPinPostRoute
        when {
            route == null -> item
            route.statusKey == statusKey -> kagariPinPostItem(route.statusKey, route.accountType, pin = !pinned)
            pinned && !route.pin -> kagariPinPostItem(route.statusKey, route.accountType, pin = true)
            else -> item
        }
    }

@HiddenFromObjC
public fun List<ActionMenu>.kagariWithThreadMuted(
    rootUri: String,
    muted: Boolean,
): ImmutableList<ActionMenu> =
    kagariMapItems { item ->
        val route = item.kagariRouteIf(kagariMuteThreadTypes) as? KagariMuteThreadRoute
        if (route != null && route.rootUri == rootUri) {
            kagariMuteThreadItem(route.statusKey, route.accountType, rootUri, mute = !muted)
        } else {
            item
        }
    }

internal suspend fun CacheDatabase.kagariRewriteCachedPosts(
    accountType: DbAccountType,
    needle: String,
    transform: (UiTimelineV2.Post) -> UiTimelineV2.Post,
) {
    connect {
        statusDao()
            .kagariGetContaining(accountType, needle.encodeToByteArray())
            .forEach { status ->
                val post = status.content as? UiTimelineV2.Post ?: return@forEach
                val next = transform(post)
                if (next != post) {
                    statusDao().update(
                        statusKey = status.statusKey,
                        accountType = accountType,
                        content = next,
                        renderHash = next.renderHash,
                        text = next.searchText,
                    )
                }
            }
    }
}

internal fun kagariPinMenuNeedle(item: ActionMenu.Item): String? {
    val url = (item.clickEvent as? ClickEvent.Deeplink)?.url ?: return null
    val hex =
        KagariPinPostRoute
            .serializer()
            .descriptor.serialName
            .encodeToByteArray()
            .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    return listOf(hex, hex.uppercase()).firstOrNull { it in url }
}

@HiddenFromObjC
public class KagariCachedMenus(
    private val accountType: AccountType,
) {
    private val database: CacheDatabase by koinInject()

    public suspend fun setPinned(
        statusKey: MicroBlogKey,
        pinned: Boolean,
    ) {
        val dbAccountType = accountType as? DbAccountType ?: return
        val accountKey = (accountType as? AccountType.Specific)?.accountKey ?: return
        val needle = kagariPinMenuNeedle(kagariPinPostItem(statusKey, accountType, pin = pinned)) ?: accountKey.id
        database.kagariRewriteCachedPosts(dbAccountType, needle = needle) { post ->
            post.copy(actions = post.actions.kagariWithPinned(statusKey, pinned))
        }
        database.connect {
            database.pagingTimelineDao().kagariDeletePinnedRows(dbAccountType, accountKey.toString())
        }
    }

    public suspend fun removeFromStatusDetails(statusKey: MicroBlogKey) {
        val dbAccountType = accountType as? DbAccountType ?: return
        database.connect {
            database.pagingTimelineDao().kagariDeleteFromStatusDetails(DbStatus.createId(dbAccountType, statusKey))
        }
    }

    public suspend fun setPixivAuthorFollowed(
        userKey: MicroBlogKey,
        followed: Boolean,
    ) {
        val dbAccountType = accountType as? DbAccountType ?: return
        val accountKey = (accountType as? AccountType.Specific)?.accountKey ?: return
        database.kagariRewriteCachedPosts(dbAccountType, needle = userKey.id) { post ->
            if (post.user?.key != userKey) {
                post
            } else {
                post.copy(
                    actions =
                        post.actions.withPixivFollowState(
                            statusKey = post.statusKey,
                            accountKey = accountKey,
                            userKey = userKey,
                            followed = followed,
                        ),
                )
            }
        }
    }

    public suspend fun forgetTimelines() {
        val dbAccountType = accountType as? DbAccountType ?: return
        database.connect {
            database.pagingTimelineDao().deleteByAccountType(dbAccountType)
        }
        database.timelineResets.value += 1
    }

    public suspend fun setThreadMuted(
        rootUri: String,
        muted: Boolean,
    ) {
        val dbAccountType = accountType as? DbAccountType ?: return
        database.kagariRewriteCachedPosts(dbAccountType, needle = rootUri.substringAfterLast('/')) { post ->
            post.copy(actions = post.actions.kagariWithThreadMuted(rootUri, muted))
        }
    }
}
