package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.DbAccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.model.PlatformRegistry
import dev.dimension.flare.ui.model.KagariPostJudge
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal fun CacheDatabase.kagariUserMutes(): Flow<Map<Pair<AccountType, MicroBlogKey>, Boolean>> =
    userDao()
        .getAllUserRelations()
        .map { relations ->
            relations.associate { (it.accountType as AccountType to it.userKey) to it.relation.muted }
        }.distinctUntilChanged()

private val kagariOwnMutes = MutableStateFlow<Set<Pair<AccountType, MicroBlogKey>>>(emptySet())

internal fun kagariRememberOwnMute(
    accountType: AccountType,
    userKey: MicroBlogKey,
) {
    kagariOwnMutes.update { it + (accountType to userKey) }
}

internal suspend fun CacheDatabase.kagariRefreshMutes(posts: List<UiTimelineV2.Post>) {
    val received =
        posts
            .filter { it.platformId == KagariPostActionPlatforms.BLUESKY }
            .mapNotNull { post ->
                val userKey = post.user?.key ?: return@mapNotNull null
                val muted = post.actions.kagariUserMuted() ?: return@mapNotNull null
                (post.accountType to userKey) to muted
            }.toMap() - kagariOwnMutes.value
    received.keys.groupBy({ it.first as DbAccountType }, { it.second }).forEach { (accountType, userKeys) ->
        userKeys
            .chunked(500)
            .flatMap { userDao().kagariUserRelations(accountType, it) }
            .forEach { saved ->
                val muted = received.getValue((saved.accountType as AccountType) to saved.userKey)
                if (saved.relation.muted != muted) {
                    userDao().insertUserRelation(saved.copy(relation = saved.relation.copy(muted = muted)))
                }
            }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun PlatformRegistry.kagariPostJudges(): Flow<Map<String, KagariPostJudge>> =
    platforms.flatMapLatest { specs ->
        val judges = specs.mapNotNull { spec -> spec.kagariPostJudge?.map { spec.platformId to it } }
        if (judges.isEmpty()) {
            flowOf(emptyMap())
        } else {
            combine(judges) { it.toMap() }
        }
    }

internal class KagariDisplay(
    val judges: Map<String, KagariPostJudge>,
    val muteOverrides: Map<Pair<AccountType, MicroBlogKey>, Boolean>,
)

internal fun kagariDisplay(
    database: CacheDatabase,
    platformRegistry: PlatformRegistry,
): Flow<KagariDisplay> = combine(platformRegistry.kagariPostJudges(), database.kagariUserMutes(), ::KagariDisplay)

internal fun UiTimelineV2.kagariForDisplay(display: KagariDisplay): UiTimelineV2 =
    kagariJudged(display.judges).kagariWithMuteOverrides(display.muteOverrides)

internal fun UiTimelineV2.kagariJudged(judges: Map<String, KagariPostJudge>): UiTimelineV2 {
    if (judges.isEmpty()) return this
    return kagariMapPosts { post -> judges[post.platformId]?.judge(post) ?: post }
}

internal fun UiTimelineV2.kagariWithMuteOverrides(overrides: Map<Pair<AccountType, MicroBlogKey>, Boolean>): UiTimelineV2 {
    if (overrides.isEmpty()) return this
    return kagariMapPosts { it.kagariWithMuteOverrides(overrides) }
}

private fun UiTimelineV2.kagariMapPosts(transform: (UiTimelineV2.Post) -> UiTimelineV2.Post): UiTimelineV2 =
    when (this) {
        is UiTimelineV2.Post -> transform(this)
        is UiTimelineV2.TimelinePostItem -> kagariMapPosts(transform)
        else -> this
    }

private fun UiTimelineV2.TimelinePostItem.kagariMapPosts(
    transform: (UiTimelineV2.Post) -> UiTimelineV2.Post,
): UiTimelineV2.TimelinePostItem {
    val nextPost = transform(post)
    val nextRepost = presentation.repost?.let(transform)
    val nextQuotes = presentation.quotes.map(transform)
    val nextParents = presentation.inlineParents.map { it.kagariMapPosts(transform) }
    val presentationChanged =
        nextRepost !== presentation.repost ||
            nextQuotes.indices.any { nextQuotes[it] !== presentation.quotes[it] } ||
            nextParents.indices.any { nextParents[it] !== presentation.inlineParents[it] }
    if (nextPost === post && !presentationChanged) return this
    return copy(
        post = nextPost,
        presentation =
            if (presentationChanged) {
                presentation.copy(
                    repost = nextRepost,
                    quotes = nextQuotes.toPersistentList(),
                    inlineParents = nextParents.toPersistentList(),
                )
            } else {
                presentation
            },
    )
}

private fun UiTimelineV2.Post.kagariWithMuteOverrides(overrides: Map<Pair<AccountType, MicroBlogKey>, Boolean>): UiTimelineV2.Post {
    val user = user ?: return this
    val muted = overrides[accountType to user.key] ?: return this
    val handle = user.handle.display
    val accountKey = (accountType as? AccountType.Specific)?.accountKey
    val nextActions = actions.kagariWithUserMuted(accountKey, user.key, handle, muted)
    if (nextActions == actions) return this
    return copy(actions = nextActions)
}
