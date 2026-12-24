package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal object KagariUserMuteOverrides {
    private val state = MutableStateFlow<Map<Pair<AccountType, MicroBlogKey>, Boolean>>(emptyMap())

    val flow: StateFlow<Map<Pair<AccountType, MicroBlogKey>, Boolean>> = state.asStateFlow()

    fun set(
        accountType: AccountType,
        userKey: MicroBlogKey,
        muted: Boolean,
    ) {
        state.update { it + ((accountType to userKey) to muted) }
    }
}

internal fun UiTimelineV2.kagariWithMuteOverrides(overrides: Map<Pair<AccountType, MicroBlogKey>, Boolean>): UiTimelineV2 {
    if (overrides.isEmpty()) return this
    return when (this) {
        is UiTimelineV2.Post -> {
            kagariWithMuteOverrides(overrides)
        }

        is UiTimelineV2.TimelinePostItem -> {
            kagariWithMuteOverrides(overrides)
        }

        else -> {
            this
        }
    }
}

private fun UiTimelineV2.TimelinePostItem.kagariWithMuteOverrides(
    overrides: Map<Pair<AccountType, MicroBlogKey>, Boolean>,
): UiTimelineV2.TimelinePostItem {
    val nextPost = post.kagariWithMuteOverrides(overrides)
    val nextRepost = presentation.repost?.kagariWithMuteOverrides(overrides)
    val nextQuotes = presentation.quotes.map { it.kagariWithMuteOverrides(overrides) }
    val nextParents = presentation.inlineParents.map { it.kagariWithMuteOverrides(overrides) }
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
