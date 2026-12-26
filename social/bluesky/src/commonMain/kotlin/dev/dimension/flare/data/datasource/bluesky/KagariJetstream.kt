package dev.dimension.flare.data.datasource.bluesky

import app.bsky.graph.GetFollowsQueryParams
import dev.dimension.flare.data.datasource.microblog.KagariSocketTarget
import dev.dimension.flare.data.datasource.microblog.kagariWebSocketSignal
import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import sh.christian.ozone.api.Did

internal fun kagariJetstreamHomeSignal(
    accountKey: MicroBlogKey,
    getService: suspend () -> BlueskyService,
): Flow<Unit> {
    var dids: List<String>? = null
    return kagariWebSocketSignal(
        proxy = ProxyRef.forAccount(accountKey),
        target = {
            val wanted = dids ?: getService().kagariFollowDids(accountKey).also { dids = it }
            KagariSocketTarget(
                url = KAGARI_JETSTREAM_URL,
                messages = listOf(kagariJetstreamOptions(wanted)),
            )
        },
        matches = { it.contains("\"operation\":\"create\"") },
    )
}

private suspend fun BlueskyService.kagariFollowDids(accountKey: MicroBlogKey): List<String> {
    val dids = linkedSetOf(accountKey.id)
    var cursor: String? = null
    do {
        val page =
            getFollows(GetFollowsQueryParams(actor = Did(accountKey.id), limit = 100, cursor = cursor))
                .requireSuccess()
        page.follows.forEach { dids += it.did.did }
        cursor = page.cursor?.takeIf { page.follows.isNotEmpty() }
    } while (cursor != null && dids.size < KAGARI_JETSTREAM_MAX_DIDS)
    return dids.take(KAGARI_JETSTREAM_MAX_DIDS)
}

private fun kagariJetstreamOptions(dids: List<String>): String =
    buildJsonObject {
        put("type", "options_update")
        putJsonObject("payload") {
            putJsonArray("wantedCollections") {
                KAGARI_JETSTREAM_COLLECTIONS.forEach { add(it) }
            }
            putJsonArray("wantedDids") {
                dids.forEach { add(it) }
            }
            put("maxMessageSizeBytes", KAGARI_JETSTREAM_MAX_MESSAGE_BYTES)
        }
    }.toString()

private val KAGARI_JETSTREAM_COLLECTIONS = listOf("app.bsky.feed.post", "app.bsky.feed.repost")

private const val KAGARI_JETSTREAM_URL =
    "wss://jetstream2.us-east.bsky.network/subscribe" +
        "?wantedCollections=app.bsky.feed.post&wantedCollections=app.bsky.feed.repost&requireHello=true"

private const val KAGARI_JETSTREAM_MAX_DIDS = 10_000

private const val KAGARI_JETSTREAM_MAX_MESSAGE_BYTES = 4_096
