package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.data.datasource.microblog.paging.RemoteLoader
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.coroutines.flow.first
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
public interface AuthenticatedMicroblogDataSource : MicroblogDataSource {
    public val accountKey: MicroBlogKey
}

@HiddenFromObjC
public interface NotificationTimelineDataSource : AuthenticatedMicroblogDataSource {
    public fun notification(type: NotificationFilter = NotificationFilter.All): RemoteLoader<UiTimelineV2>

    public val supportedNotificationFilter: List<NotificationFilter>
}

@HiddenFromObjC
public interface ComposeDataSource : AuthenticatedMicroblogDataSource {
    public suspend fun compose(
        data: ComposeData,
        progress: () -> Unit,
    ) {
        publish(kagariValidateCompose(data), progress)
    }

    public val kagariSupportsThread: Boolean
        get() = composeConfig(ComposeType.New).kagariThread

    public suspend fun kagariPublishThreadItem(
        data: ComposeData,
        parent: KagariPostedRef?,
        progress: () -> Unit,
    ): KagariPostedRef = throw UnsupportedOperationException("This account does not support threads.")

    public suspend fun kagariComposeThread(
        items: List<ComposeData>,
        start: Int,
        parent: KagariPostedRef?,
        progress: () -> Unit,
        onPosted: suspend (index: Int, posted: KagariPostedRef) -> Unit,
    ) {
        require(kagariSupportsThread) { "This account does not support threads." }
        if (items.isNotEmpty() && start == items.size && parent != null) return
        require(start in items.indices) { "Nothing left to post in this thread." }
        require(start == 0 || parent != null) { "The previous post of this thread is missing." }
        val validated = items.drop(start).map { kagariValidateCompose(it) }
        var previous = parent
        validated.forEachIndexed { offset, data ->
            val posted = kagariPublishThreadItem(data, previous, progress)
            previous = posted
            onPosted(start + offset, posted)
        }
    }

    public suspend fun kagariValidateCompose(data: ComposeData): ComposeData {
        // ponytail: Use cached/default limits like the editor; add provider expiry if stale limits cause failures.
        val config = composeConfig(data.type)
        require(data.type in config.supportedTypes) { "This account does not support ${data.type.name.lowercase()} posts." }
        val poll =
            data.poll?.let { poll ->
                val support = requireNotNull(config.poll) { "This account does not support polls for this post." }
                val options = requireNotNull(support.validOptions(poll.options)) { "The poll options do not meet this account's limits." }
                require(support.allowsMultiple || !poll.multiple) { "This account only supports single-choice polls." }
                require(support.allowsMedia || data.medias.isEmpty()) { "This account does not support polls with attachments." }
                poll.copy(options = options)
            }
        val visibility = data.visibility ?: config.visibility?.defaultVisibility ?: UiTimelineV2.Post.Visibility.Public
        require(
            config.visibility?.allVisibilities?.contains(visibility)
                ?: (visibility == UiTimelineV2.Post.Visibility.Public),
        ) { "The selected visibility is not supported by this account for this post." }
        val remaining = config.text?.remainingLength(data.content, data.spoilerText)?.first()
        require(remaining?.isValid != false) { "Post text exceeds the platform limits." }
        return data.copy(visibility = visibility, poll = poll)
    }

    // Platform hook; callers use compose to validate before uploading media.
    public suspend fun publish(
        data: ComposeData,
        progress: () -> Unit,
    )

    public fun composeConfig(type: ComposeType): ComposeConfig
}
