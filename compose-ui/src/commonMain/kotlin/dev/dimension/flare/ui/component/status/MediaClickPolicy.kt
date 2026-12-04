package dev.dimension.flare.ui.component.status

import dev.dimension.flare.data.datasource.microblog.KagariPostActionPlatforms
import dev.dimension.flare.ui.model.ClickContext
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.toUri

public fun UiTimelineV2.Post.resolvedMediaClickPolicy(
    pixivOpensPost: Boolean,
): UiTimelineV2.Post.MediaClickPolicy =
    if (pixivOpensPost && platformId == KagariPostActionPlatforms.PIXIV) {
        UiTimelineV2.Post.MediaClickPolicy.OpenPostClickEvent
    } else {
        mediaClickPolicy
    }

internal fun UiTimelineV2.Post.openMedia(
    index: Int,
    launcher: (String) -> Unit,
    pixivOpensPost: Boolean = false,
) {
    val media = images.getOrNull(index) ?: return
    when (resolvedMediaClickPolicy(pixivOpensPost)) {
        UiTimelineV2.Post.MediaClickPolicy.OpenStatusMedia -> {
            launcher(statusMediaRoute(media, index).toUri())
        }

        UiTimelineV2.Post.MediaClickPolicy.OpenPostClickEvent -> {
            onClicked.invoke(ClickContext(launcher = launcher))
        }
    }
}

private fun UiTimelineV2.Post.statusMediaRoute(
    media: UiMedia,
    index: Int,
): DeeplinkRoute.Media.StatusMedia =
    DeeplinkRoute.Media.StatusMedia(
        statusKey = statusKey,
        accountType = accountType,
        index = index,
        preview =
            when (media) {
                is UiMedia.Image -> media.previewUrl
                is UiMedia.Video -> media.thumbnailUrl
                is UiMedia.Gif -> media.previewUrl
                is UiMedia.Ugoira -> media.previewUrl
                is UiMedia.Audio -> null
            },
        aspectRatio =
            when (media) {
                is UiMedia.Image -> media.aspectRatio
                is UiMedia.Video -> media.aspectRatio
                is UiMedia.Gif -> media.aspectRatio
                is UiMedia.Ugoira -> media.aspectRatio
                is UiMedia.Audio -> 0f
            },
        previewIsImage = media is UiMedia.Image,
    )
