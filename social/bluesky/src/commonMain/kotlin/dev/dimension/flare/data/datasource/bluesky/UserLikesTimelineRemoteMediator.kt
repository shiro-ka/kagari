package dev.dimension.flare.data.datasource.bluesky

import androidx.paging.ExperimentalPagingApi
import app.bsky.feed.FeedViewPost
import app.bsky.feed.GetActorLikesQueryParams
import app.bsky.feed.GetPostsQueryParams
import dev.dimension.flare.data.datasource.microblog.paging.CacheableRemoteLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.KagariAtprotoRepos
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.collections.immutable.toPersistentList
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import sh.christian.ozone.api.AtUri
import sh.christian.ozone.api.Did

@OptIn(ExperimentalPagingApi::class)
internal class UserLikesTimelineRemoteMediator(
    private val getService: suspend () -> BlueskyService,
    private val accountKey: MicroBlogKey,
    private val userKey: MicroBlogKey = accountKey,
) : CacheableRemoteLoader<UiTimelineV2> {
    override val pagingKey =
        if (userKey == accountKey) {
            "user_timeline_likes_$accountKey"
        } else {
            "user_timeline_likes_${userKey}_$accountKey"
        }

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val cursor =
            when (request) {
                PagingRequest.Refresh -> null
                is PagingRequest.Prepend -> return PagingResult(endOfPaginationReached = true)
                is PagingRequest.Append -> request.nextKey
            }
        return if (userKey == accountKey) {
            loadOwn(pageSize, cursor)
        } else {
            loadFromRepo(pageSize, cursor)
        }
    }

    private suspend fun loadOwn(
        pageSize: Int,
        cursor: String?,
    ): PagingResult<UiTimelineV2> {
        val response =
            getService()
                .getActorLikes(
                    GetActorLikesQueryParams(
                        actor = Did(did = accountKey.id),
                        limit = pageSize.toLong(),
                        cursor = cursor,
                    ),
                ).maybeResponse()
                ?: return PagingResult(endOfPaginationReached = true)
        return PagingResult(
            endOfPaginationReached = response.cursor == null,
            data = response.feed.renderWithDownloadUrls(accountKey),
            nextKey = response.cursor,
        )
    }

    private suspend fun loadFromRepo(
        pageSize: Int,
        cursor: String?,
    ): PagingResult<UiTimelineV2> {
        val page =
            KagariAtprotoRepos.listRecords(
                accountKey = accountKey,
                did = userKey.id,
                collection = "app.bsky.feed.like",
                limit = pageSize.coerceAtMost(GET_POSTS_LIMIT),
                cursor = cursor,
            ) ?: return PagingResult(endOfPaginationReached = true)
        val uris =
            page.records.mapNotNull { record ->
                ((record["value"] as? JsonObject)?.get("subject") as? JsonObject)
                    ?.get("uri")
                    ?.let { it as? JsonPrimitive }
                    ?.takeIf { it.isString }
                    ?.content
                    ?.takeIf { it.startsWith("at://") && it.contains("/app.bsky.feed.post/") }
            }.distinct()
        val posts =
            if (uris.isEmpty()) {
                emptyList()
            } else {
                val found =
                    getService()
                        .getPosts(GetPostsQueryParams(uris.map(::AtUri).toPersistentList()))
                        .maybeResponse()
                        ?.posts
                        .orEmpty()
                        .associateBy { it.uri.atUri }
                uris.mapNotNull { found[it] }
            }
        val nextKey = page.cursor?.takeIf { it != cursor && page.records.isNotEmpty() }
        return PagingResult(
            endOfPaginationReached = nextKey == null,
            data = posts.map(::FeedViewPost).renderWithDownloadUrls(accountKey),
            nextKey = nextKey,
        )
    }

    private companion object {
        const val GET_POSTS_LIMIT = 25
    }
}
