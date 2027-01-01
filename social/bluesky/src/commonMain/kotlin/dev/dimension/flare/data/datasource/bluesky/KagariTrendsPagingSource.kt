package dev.dimension.flare.data.datasource.bluesky

import app.bsky.unspecced.GetTrendsQueryParams
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.datasource.microblog.paging.RemoteLoader
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.ui.model.UiHashtag

internal class KagariTrendsPagingSource(
    private val getService: suspend () -> BlueskyService,
) : RemoteLoader<UiHashtag> {
    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiHashtag> {
        if (request !is PagingRequest.Refresh) {
            return PagingResult(endOfPaginationReached = true)
        }
        val trends =
            getService()
                .getTrendsUnspecced(GetTrendsQueryParams(limit = KAGARI_TRENDS_LIMIT))
                .requireSuccess()
                .trends
        return PagingResult(
            endOfPaginationReached = true,
            data =
                trends.map {
                    UiHashtag(
                        hashtag = it.displayName,
                        description = it.description?.takeIf { text -> text.isNotBlank() },
                        searchContent = it.displayName,
                    )
                },
        )
    }
}

private const val KAGARI_TRENDS_LIMIT = 25L
