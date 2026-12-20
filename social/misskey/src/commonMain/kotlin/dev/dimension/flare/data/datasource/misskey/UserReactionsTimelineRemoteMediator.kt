package dev.dimension.flare.data.datasource.misskey

import dev.dimension.flare.data.datasource.microblog.paging.CacheableRemoteLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.network.misskey.MisskeyService
import dev.dimension.flare.data.network.misskey.api.model.UsersReactionsRequest
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.render

internal class UserReactionsTimelineRemoteMediator(
    private val accountKey: MicroBlogKey,
    private val service: MisskeyService,
    private val userKey: MicroBlogKey,
) : CacheableRemoteLoader<UiTimelineV2> {
    override val pagingKey: String = "user_reactions_${userKey}_$accountKey"

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val untilId =
            when (request) {
                PagingRequest.Refresh -> null
                is PagingRequest.Prepend -> return PagingResult(endOfPaginationReached = true)
                is PagingRequest.Append -> request.nextKey
            }
        val response =
            service.usersReactions(
                UsersReactionsRequest(
                    userId = userKey.id,
                    limit = pageSize,
                    untilId = untilId,
                ),
            )
        return PagingResult(
            endOfPaginationReached = response.isEmpty(),
            data = response.mapNotNull { it.note }.distinctBy { it.id }.render(accountKey),
            nextKey = response.lastOrNull()?.id,
        )
    }
}
