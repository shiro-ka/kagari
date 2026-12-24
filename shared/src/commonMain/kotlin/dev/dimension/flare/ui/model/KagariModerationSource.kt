package dev.dimension.flare.ui.model

import androidx.compose.runtime.Immutable
import dev.dimension.flare.common.SerializableImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
@Immutable
public data class KagariModerationSource public constructor(
    val labels: SerializableImmutableList<KagariModerationLabel> = persistentListOf(),
    val texts: SerializableImmutableList<KagariModerationText> = persistentListOf(),
    val embedded: Boolean = false,
)

@Serializable
@Immutable
public data class KagariModerationLabel public constructor(
    val value: String,
    val src: String,
)

@Serializable
@Immutable
public data class KagariModerationText public constructor(
    val text: String,
    val tags: SerializableImmutableList<String> = persistentListOf(),
    val languages: SerializableImmutableList<String> = persistentListOf(),
    val authorFollowed: Boolean = false,
)

public fun interface KagariPostJudge {
    public fun judge(post: UiTimelineV2.Post): UiTimelineV2.Post
}
