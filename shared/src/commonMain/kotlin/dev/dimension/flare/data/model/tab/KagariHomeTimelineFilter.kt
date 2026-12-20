package dev.dimension.flare.data.model.tab

import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiStrings
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.asTimelinePostItem
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
public enum class KagariHomeTimelineFilter(
    public val value: String,
    internal val title: UiStrings,
) {
    All("all", UiStrings.KagariTimelineSwitchAll),
    NoReposts("no_reposts", UiStrings.KagariTimelineSwitchNoReposts),
    MediaOnly("media_only", UiStrings.KagariTimelineSwitchMediaOnly),
    ;

    public fun pagingKey(
        prefix: String,
        accountKey: MicroBlogKey,
    ): String = if (this == All) "${prefix}_$accountKey" else "${prefix}_${value}_$accountKey"

    public fun keep(item: UiTimelineV2): Boolean {
        if (this == All) return true
        val post = item.asTimelinePostItem() ?: return false
        return when (this) {
            All -> true
            NoReposts -> post.presentation.repost == null
            MediaOnly -> post.displayPost.images.isNotEmpty()
        }
    }

    public companion object {
        public val switch: KagariTimelineSwitch =
            KagariTimelineSwitch(
                options = entries.map { KagariTimelineSwitch.Option(it.value, it.title) },
                defaultValue = All.value,
            )

        public fun of(value: String): KagariHomeTimelineFilter = entries.firstOrNull { it.value == value } ?: All
    }
}
