package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.cache.connect
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.DbAccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.KagariMuteThreadRoute
import dev.dimension.flare.ui.route.KagariPinPostRoute
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlin.native.HiddenFromObjC

private const val KAGARI_CACHED_POSTS_PAGE_SIZE = 100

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
    first: List<MicroBlogKey> = emptyList(),
    transform: (UiTimelineV2.Post) -> UiTimelineV2.Post,
) {
    suspend fun rewrite(posts: Map<MicroBlogKey, UiTimelineV2.Post>) {
        val changed = posts.mapValues { (_, post) -> transform(post) }.filter { (statusKey, next) -> next != posts[statusKey] }
        if (changed.isEmpty()) return
        connect {
            changed.forEach { (statusKey, next) ->
                statusDao().update(
                    statusKey = statusKey,
                    accountType = accountType,
                    content = next,
                    renderHash = next.renderHash,
                    text = next.searchText,
                )
            }
        }
    }
    if (first.isNotEmpty()) {
        rewrite(
            statusDao()
                .getByKeys(first, accountType)
                .mapNotNull { status -> (status.content as? UiTimelineV2.Post)?.let { status.statusKey to it } }
                .toMap(),
        )
    }
    val posts = mutableMapOf<MicroBlogKey, UiTimelineV2.Post>()
    var afterId: String? = null
    do {
        val page =
            pagingTimelineDao().getByAccountTypeWithStatus(
                accountType = accountType,
                afterId = afterId,
                limit = KAGARI_CACHED_POSTS_PAGE_SIZE,
            )
        page.forEach { item ->
            (listOf(item.status.status.data) + item.status.references.mapNotNull { it.status?.data }).forEach { status ->
                val content = status.content
                if (content is UiTimelineV2.Post) {
                    posts[status.statusKey] = content
                }
            }
        }
        afterId = page.lastOrNull()?.timeline?._id
    } while (page.size == KAGARI_CACHED_POSTS_PAGE_SIZE)
    rewrite(posts - first.toSet())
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
        database.kagariRewriteCachedPosts(dbAccountType, first = listOf(statusKey)) { post ->
            post.copy(actions = post.actions.kagariWithPinned(statusKey, pinned))
        }
    }

    public suspend fun setThreadMuted(
        statusKey: MicroBlogKey,
        rootUri: String,
        muted: Boolean,
    ) {
        val dbAccountType = accountType as? DbAccountType ?: return
        database.kagariRewriteCachedPosts(dbAccountType, first = listOf(statusKey)) { post ->
            post.copy(actions = post.actions.kagariWithThreadMuted(rootUri, muted))
        }
    }
}
