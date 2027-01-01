package dev.dimension.flare.data.datasource.bluesky

import androidx.paging.ExperimentalPagingApi
import app.bsky.feed.FeedViewPost
import app.bsky.feed.GetPostsQueryParams
import app.bsky.unspecced.GetPostThreadV2QueryParams
import app.bsky.unspecced.GetPostThreadV2Sort
import app.bsky.unspecced.GetPostThreadV2ThreadItem
import app.bsky.unspecced.GetPostThreadV2ThreadItemValueUnion
import dev.dimension.flare.data.datasource.microblog.paging.ContextUpdate
import dev.dimension.flare.data.datasource.microblog.paging.KAGARI_STATUS_DETAIL_PREFIX
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.datasource.microblog.paging.PostContextLoader
import dev.dimension.flare.data.datasource.microblog.paging.toContextUpdate
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.data.network.bluesky.resolveBlueskyVideoDownloadUrls
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.render
import kotlinx.collections.immutable.persistentListOf
import sh.christian.ozone.api.AtUri

@OptIn(ExperimentalPagingApi::class)
internal class StatusDetailRemoteMediator(
    override val statusKey: MicroBlogKey,
    private val getService: suspend () -> BlueskyService,
    override val accountKey: MicroBlogKey,
    private val statusOnly: Boolean,
    private val sort: GetPostThreadV2Sort,
    private val showHiddenReplies: suspend () -> Boolean = { false },
) : PostContextLoader {
    override val pagingKey: String =
        buildString {
            append(KAGARI_STATUS_DETAIL_PREFIX)
            if (statusOnly) {
                append("status_only_")
            }
            append(statusKey.toString())
            append("_")
            append(accountKey.toString())
            if (sort != GetPostThreadV2Sort.Top) {
                append("_")
                append(sort.value)
            }
        }
    override val collapseReplyChains: Boolean = false

    override fun contextUpdate(
        request: PagingRequest,
        result: PagingResult<UiTimelineV2>,
        initial: Boolean,
    ): ContextUpdate =
        if (request == PagingRequest.Refresh && !statusOnly) {
            ContextUpdate(posts = result.data)
        } else {
            result.toContextUpdate(statusKey, if (initial) PagingRequest.Refresh else request, initial)
        }

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val service = getService()
        var kagariHasHiddenReplies = false
        val result: List<UiTimelineV2> =
            when (request) {
                is PagingRequest.Append -> {
                    if (statusOnly) {
                        return PagingResult(
                            endOfPaginationReached = true,
                        )
                    } else if (request.nextKey == KAGARI_HIDDEN_REPLIES_KEY) {
                        return PagingResult(
                            endOfPaginationReached = true,
                            data = service.kagariHiddenReplies(statusKey, accountKey),
                        )
                    } else {
                        val context =
                            service
                                .getPostThreadV2Unspecced(
                                    GetPostThreadV2QueryParams(
                                        AtUri(statusKey.id),
                                        branchingFactor = 1,
                                        below = 10,
                                        sort = sort,
                                    ),
                                ).requireSuccess()
                        kagariHasHiddenReplies = context.hasOtherReplies == true && showHiddenReplies()
                        context.thread.renderThread(
                            accountKey,
                            resolveBlueskyVideoDownloadUrls(
                                context.thread.mapNotNull { (it.value as? GetPostThreadV2ThreadItemValueUnion.Post)?.value?.post },
                                accountKey,
                            ),
                        )
                    }
                }

                is PagingRequest.Prepend -> {
                    return PagingResult(
                        endOfPaginationReached = true,
                    )
                }

                PagingRequest.Refresh -> {
                    val current =
                        service
                            .getPosts(
                                GetPostsQueryParams(
                                    persistentListOf(AtUri(statusKey.id)),
                                ),
                            ).requireSuccess()
                            .posts
                            .firstOrNull()
                    listOfNotNull(current).map(::FeedViewPost).renderWithDownloadUrls(accountKey)
                }
            }

        if (kagariHasHiddenReplies) {
            return PagingResult(
                endOfPaginationReached = false,
                data = result,
                nextKey = KAGARI_HIDDEN_REPLIES_KEY,
            )
        }
        val shouldLoadMore = !(request is PagingRequest.Append || statusOnly)
        return PagingResult(
            endOfPaginationReached = !shouldLoadMore,
            data = result,
            nextKey = if (shouldLoadMore) pagingKey else null,
        )
    }
}

internal fun List<GetPostThreadV2ThreadItem>.renderThread(
    accountKey: MicroBlogKey,
    downloadUrls: Map<String, String> = emptyMap(),
): List<UiTimelineV2> =
    mapNotNull { item ->
        when (val value = item.value) {
            is GetPostThreadV2ThreadItemValueUnion.Post -> {
                listOf(
                    FeedViewPost(value.value.post),
                ).render(accountKey, downloadUrls).firstOrNull()
            }

            else -> {
                null
            }
        }
    }
