package dev.dimension.flare.data.datasource.xqt

import androidx.paging.ExperimentalPagingApi
import dev.dimension.flare.common.encodeJson
import dev.dimension.flare.data.database.cache.mapper.cursor
import dev.dimension.flare.data.database.cache.mapper.tweets
import dev.dimension.flare.data.datasource.microblog.paging.CacheableRemoteLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.model.tab.KagariHomeTimelineFilter
import dev.dimension.flare.data.network.xqt.XQTService
import dev.dimension.flare.data.network.xqt.rateLimitRemaining
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.render
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal const val HOME_GAP_FILL_RESERVE = 50

internal val homeGapFillInterval: Duration = 1500.milliseconds

@OptIn(ExperimentalPagingApi::class)
internal class HomeTimelineRemoteMediator(
    private val service: XQTService,
    private val accountKey: MicroBlogKey,
    private val enableRanking: Boolean = false,
    private val filter: KagariHomeTimelineFilter = KagariHomeTimelineFilter.All,
) : CacheableRemoteLoader<UiTimelineV2> {
    override val canJoinTimeline: Boolean get() = !enableRanking
    override val pagingKey: String = filter.pagingKey(if (enableRanking) "popular" else "home", accountKey)
    override val gapFillInterval: Duration = homeGapFillInterval

    @Volatile
    private var remaining: Int? = null

    override val canContinueGapFill: Boolean
        get() = remaining.let { it == null || it >= HOME_GAP_FILL_RESERVE }

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val raw =
            when (request) {
                PagingRequest.Refresh -> {
                    service.getHomeLatestTimeline(
                        variables =
                            HomeTimelineRequest(
                                count = pageSize.toLong(),
                                enableRanking = enableRanking,
                            ).encodeJson(),
                    )
                }

                is PagingRequest.Prepend -> {
                    return PagingResult(
                        endOfPaginationReached = true,
                    )
                }

                is PagingRequest.Append -> {
                    service.getHomeLatestTimeline(
                        variables =
                            HomeTimelineRequest(
                                count = pageSize.toLong(),
                                enableRanking = enableRanking,
                                cursor = request.nextKey,
                            ).encodeJson(),
                    )
                }
            }
        raw.rateLimitRemaining?.let { remaining = it }
        val response = raw.requireSuccess().body()
        val timeline =
            response
                ?.data
                ?.home
                ?.homeTimelineUrt
        val cursor = timeline?.instructions.orEmpty().cursor()
        val tweet = timeline?.tweets().orEmpty()

        return PagingResult(
            endOfPaginationReached = tweet.isEmpty(),
            data = tweet.mapNotNull { it.render(accountKey) }.filter(filter::keep),
            nextKey = cursor,
        )
    }
}

@OptIn(ExperimentalPagingApi::class)
internal class FeaturedTimelineRemoteMediator(
    private val service: XQTService,
    private val accountKey: MicroBlogKey,
) : CacheableRemoteLoader<UiTimelineV2> {
    override val pagingKey: String = "featured_$accountKey"
    override val refreshGapOncePerSession = true

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val response =
            when (request) {
                PagingRequest.Refresh -> {
                    service.getHomeTimeline(
                        variables =
                            HomeTimelineRequest(
                                count = pageSize.toLong(),
                            ).encodeJson(),
                    )
                }

                is PagingRequest.Prepend -> {
                    return PagingResult(
                        endOfPaginationReached = true,
                    )
                }

                is PagingRequest.Append -> {
                    service.getHomeTimeline(
                        variables =
                            HomeTimelineRequest(
                                count = pageSize.toLong(),
                                cursor = request.nextKey,
                            ).encodeJson(),
                    )
                }
            }.requireSuccess().body()
        val timeline =
            response
                ?.data
                ?.home
                ?.homeTimelineUrt
        val tweet = timeline?.tweets().orEmpty()

        return PagingResult(
            endOfPaginationReached = tweet.isEmpty(),
            data = tweet.mapNotNull { it.render(accountKey) },
            nextKey = timeline?.instructions.orEmpty().cursor(),
        )
    }
}

@OptIn(ExperimentalPagingApi::class)
internal class BookmarkTimelineRemoteMediator(
    private val service: XQTService,
    private val accountKey: MicroBlogKey,
) : CacheableRemoteLoader<UiTimelineV2> {
    override val pagingKey: String = "bookmark_$accountKey"

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val response =
            when (request) {
                PagingRequest.Refresh -> {
                    service.getBookmarks(
                        variables =
                            HomeTimelineRequest(
                                count = pageSize.toLong(),
                            ).encodeJson(),
                    )
                }

                is PagingRequest.Prepend -> {
                    return PagingResult(
                        endOfPaginationReached = true,
                    )
                }

                is PagingRequest.Append -> {
                    service.getBookmarks(
                        variables =
                            HomeTimelineRequest(
                                count = pageSize.toLong(),
                                cursor = request.nextKey,
                            ).encodeJson(),
                    )
                }
            }.requireSuccess().body()
        val timeline =
            response
                ?.data
                ?.bookmarkTimelineV2
                ?.timeline
        val tweet = timeline?.tweets().orEmpty()

        return PagingResult(
            endOfPaginationReached = tweet.isEmpty(),
            data = tweet.mapNotNull { it.render(accountKey) },
            nextKey = timeline?.instructions.orEmpty().cursor(),
        )
    }
}

@Serializable
internal data class HomeTimelineRequest(
    @Required
    val count: Long? = null,
    val enableRanking: Boolean = false,
    val cursor: String? = null,
    @Required
    val includePromotedContent: Boolean = true,
    @Required
    val latestControlAvailable: Boolean = true,
    @Required
    val requestContext: String = "launch",
    @Required
    val withCommunity: Boolean = true,
    @Required
    val seenTweetIds: List<String> = emptyList(),
)
