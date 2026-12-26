package dev.dimension.flare.data.datasource.bluesky

import androidx.paging.ExperimentalPagingApi
import app.bsky.feed.GetPostsQueryParams
import app.bsky.feed.Like
import app.bsky.feed.Repost
import app.bsky.notification.ListNotificationsNotificationReason
import app.bsky.notification.ListNotificationsQueryParams
import app.bsky.notification.UpdateSeenRequest
import dev.dimension.flare.data.datasource.microblog.paging.NotificationTimelineLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.data.network.bluesky.resolveBlueskyVideoDownloadUrls
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.render
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import sh.christian.ozone.api.response.AtpResponse
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalPagingApi::class)
internal class NotificationRemoteMediator(
    private val getService: suspend () -> BlueskyService,
    private val accountKey: MicroBlogKey,
    private val onClearMarker: () -> Unit,
    private val reasons: List<String> = emptyList(),
) : NotificationTimelineLoader {
    override val pagingKey: String =
        buildString {
            append("notification_")
            append(accountKey.toString())
            if (reasons.isNotEmpty()) {
                append("_")
                append(reasons.joinToString("_"))
            }
        }

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val service = getService()
        val response =
            when (request) {
                PagingRequest.Refresh -> {
                    val requestedAt = Clock.System.now()
                    service
                        .listNotifications(
                            ListNotificationsQueryParams(
                                reasons = reasons,
                                limit = pageSize.toLong(),
                            ),
                        ).requireSuccess()
                        .also { page ->
                            if (reasons.isEmpty()) {
                                val seen =
                                    runCatching {
                                        service.updateSeen(
                                            request =
                                                UpdateSeenRequest(
                                                    seenAt =
                                                        kagariMarkReadAt(
                                                            newestAt = page.notifications.maxOfOrNull { it.indexedAt },
                                                            requestedAt = requestedAt,
                                                        ),
                                                ),
                                        )
                                    }.getOrNull()
                                if (seen is AtpResponse.Success) {
                                    onClearMarker.invoke()
                                }
                            }
                        }
                }

                is PagingRequest.Append -> {
                    service
                        .listNotifications(
                            ListNotificationsQueryParams(
                                reasons = reasons,
                                limit = pageSize.toLong(),
                                cursor = request.nextKey,
                            ),
                        ).requireSuccess()
                }

                else -> {
                    return PagingResult(
                        endOfPaginationReached = true,
                    )
                }
            }

        val referencesUri =
            response.notifications
                .mapNotNull {
                    when (it.reason) {
                        is ListNotificationsNotificationReason.Unknown -> {
                            null
                        }

                        ListNotificationsNotificationReason.Like -> {
                            it.record
                                .decodeAs<Like>()
                                .subject.uri
                        }

                        ListNotificationsNotificationReason.Repost -> {
                            it.record
                                .decodeAs<Repost>()
                                .subject.uri
                        }

                        ListNotificationsNotificationReason.Follow -> {
                            null
                        }

                        ListNotificationsNotificationReason.Mention -> {
                            it.uri
                        }

                        ListNotificationsNotificationReason.Reply -> {
                            it.uri
                        }

                        ListNotificationsNotificationReason.Quote -> {
                            it.uri
                        }

                        ListNotificationsNotificationReason.StarterpackJoined -> {
                            null
                        }

                        ListNotificationsNotificationReason.Unverified -> {
                            null
                        }

                        ListNotificationsNotificationReason.Verified -> {
                            null
                        }

                        ListNotificationsNotificationReason.LikeViaRepost -> {
                            it.record
                                .decodeAs<Like>()
                                .subject.uri
                        }

                        ListNotificationsNotificationReason.RepostViaRepost -> {
                            it.record
                                .decodeAs<Repost>()
                                .subject.uri
                        }

                        ListNotificationsNotificationReason.SubscribedPost -> {
                            it.uri
                        }

                        ListNotificationsNotificationReason.ContactMatch -> {
                            it.uri
                        }
                    }
                }.distinct()
                .toImmutableList()
        val references =
            service
                .getPosts(params = GetPostsQueryParams(uris = referencesUri))
                .maybeResponse()
                ?.posts
                .orEmpty()
                .associateBy { it.uri }
                .toImmutableMap()
        return PagingResult(
            endOfPaginationReached = response.cursor == null,
            data = response.notifications.render(accountKey, references, resolveBlueskyVideoDownloadUrls(references.values, accountKey)),
            nextKey = response.cursor,
        )
    }
}

internal fun kagariMarkReadAt(
    newestAt: Instant?,
    requestedAt: Instant,
): Instant {
    val safe = requestedAt - 10.seconds
    return newestAt?.let { maxOf(it + 1.milliseconds, safe) } ?: safe
}
