package dev.dimension.flare.data.datasource.bluesky

import dev.dimension.flare.data.network.bluesky.KagariMadoClient
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.KagariMadoProfile

internal suspend fun BlueskyDataSource.kagariLoadMadoHasBoxes(userKey: MicroBlogKey): Boolean = KagariMadoClient.hasBoxes(accountKey, userKey.id)

internal suspend fun BlueskyDataSource.kagariLoadMadoProfile(userKey: MicroBlogKey): KagariMadoProfile {
    val handle =
        kagariService()
            .kagariProfileView(accountKey, userKey.id, reuseLoaded = true)
            .handle
            .handle
    return KagariMadoClient.profile(accountKey, userKey.id, handle)
}
