package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.cache.connect
import dev.dimension.flare.data.database.cache.model.DbStatus
import dev.dimension.flare.data.datasource.microblog.paging.KAGARI_STATUS_DETAIL_PREFIX
import dev.dimension.flare.data.repository.KagariTimelineRefreshes
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.DbAccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.withPixivFollowState
import dev.dimension.flare.ui.route.KagariPinPostRoute
import kotlin.native.HiddenFromObjC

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
public class KagariCache(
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
        val key = accountKey.toString()
        KagariTimelineRefreshes.emit { pagingKey ->
            pagingKey.startsWith("user_timeline") &&
                pagingKey.endsWith(key) &&
                pagingKey.indexOf(key) < pagingKey.length - key.length
        }
    }

    public suspend fun removeFromStatusDetails(statusKey: MicroBlogKey) {
        val dbAccountType = accountType as? DbAccountType ?: return
        database.connect {
            database.pagingTimelineDao().kagariDeleteFromStatusDetails(DbStatus.createId(dbAccountType, statusKey))
        }
    }

    public fun refreshStatusDetails() {
        val key = (accountType as? AccountType.Specific)?.accountKey?.toString() ?: return
        KagariTimelineRefreshes.emit { it.startsWith(KAGARI_STATUS_DETAIL_PREFIX) && key in it }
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
