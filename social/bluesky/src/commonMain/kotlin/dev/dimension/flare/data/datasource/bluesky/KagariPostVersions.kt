package dev.dimension.flare.data.datasource.bluesky

import app.bsky.feed.GetPostVersionsQueryParams
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostVersion
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.render.toUi
import kotlinx.serialization.json.JsonObject
import sh.christian.ozone.api.AtUri

internal suspend fun BlueskyDataSource.kagariLoadPostVersions(statusKey: MicroBlogKey): List<KagariPostVersion> =
    pdsService()
        .getPostVersions(GetPostVersionsQueryParams(uri = AtUri(statusKey.id)))
        .requireSuccess()
        .versions
        .map { version ->
            val edited = version.editedAt
            KagariPostVersion(
                text =
                    runCatching { version.record.decodeAs<JsonObject>().kagariString("text") }
                        .getOrNull()
                        .orEmpty(),
                time = (edited ?: version.indexedAt).toUi(),
                edited = edited != null,
            )
        }
