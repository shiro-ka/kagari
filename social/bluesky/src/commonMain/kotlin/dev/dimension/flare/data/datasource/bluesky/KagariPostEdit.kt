package dev.dimension.flare.data.datasource.bluesky

import app.bsky.feed.GetPostsQueryParams
import app.bsky.feed.PostView
import com.atproto.repo.PutRecordRequest
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditDetail
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditFailure
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditMedia
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.model.mapper.render
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import sh.christian.ozone.api.AtUri
import sh.christian.ozone.api.Did
import sh.christian.ozone.api.Nsid
import sh.christian.ozone.api.RKey
import kotlin.time.Clock

private const val KAGARI_POST_COLLECTION = "app.bsky.feed.post"
private const val KAGARI_POST_EDIT_WINDOW_MILLIS = 5 * 60_000L
private const val KAGARI_POST_EDIT_POLLS = 12
private const val KAGARI_POST_EDIT_POLL_INTERVAL_MILLIS = 1_000L

internal fun kagariPostEditable(
    indexedAtMillis: Long,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
): Boolean = nowMillis < kagariPostEditDeadline(indexedAtMillis)

internal fun kagariPostEditDeadline(indexedAtMillis: Long): Long = indexedAtMillis + KAGARI_POST_EDIT_WINDOW_MILLIS

internal suspend fun BlueskyDataSource.kagariLoadPostEdit(statusKey: MicroBlogKey): KagariPostEditDetail {
    val service = pdsService()
    val post = service.kagariPostView(statusKey.id)
    val record = service.kagariOwnPostRecord(accountKey, statusKey.id)
    val slots = kagariAltSlots(record.value)
    val previews =
        post
            .render(accountKey)
            .images
            .map {
                when (it) {
                    is UiMedia.Image -> it.previewUrl
                    is UiMedia.Video -> it.thumbnailUrl.ifEmpty { null }
                    else -> null
                }
            }.takeIf { it.size == slots.size }
    return KagariPostEditDetail(
        text = record.value.kagariString("text").orEmpty(),
        media =
            slots.mapIndexed { index, slot ->
                KagariPostEditMedia(
                    previewUrl = previews?.get(index),
                    alt = slot.alt,
                    isVideo = slot.isVideo,
                )
            },
        deadlineEpochMillis = post.indexedAt.toEpochMilliseconds() + KAGARI_POST_EDIT_WINDOW_MILLIS,
    )
}

internal suspend fun BlueskyDataSource.kagariSavePostEditRecord(
    statusKey: MicroBlogKey,
    text: String,
    alts: List<String>,
): KagariPostEditFailure? {
    val service = pdsService()
    val post = service.kagariPostView(statusKey.id)
    if (!kagariPostEditable(post.indexedAt.toEpochMilliseconds())) return KagariPostEditFailure.Expired
    val record = service.kagariOwnPostRecord(accountKey, statusKey.id)
    val next = kagariEditedPostRecord(record.value, text, alts) ?: return KagariPostEditFailure.LinkChanged
    if (next == record.value) return null
    val repo = Did(did = accountKey.id)
    val rkey = RKey(statusKey.id.substringAfterLast('/'))
    val written =
        service
            .putRecord(
                PutRecordRequest(
                    repo = repo,
                    collection = Nsid(KAGARI_POST_COLLECTION),
                    rkey = rkey,
                    record = next.bskyJson(),
                    swapRecord = record.cid,
                ),
            ).requireSuccess()
    var read = false
    repeat(KAGARI_POST_EDIT_POLLS) {
        delay(KAGARI_POST_EDIT_POLL_INTERVAL_MILLIS)
        val current = runCatching { service.kagariPostView(statusKey.id) }.getOrNull() ?: return@repeat
        if (current.cid.cid == written.cid.cid) return null
        read = true
    }
    if (!read) return KagariPostEditFailure.Unconfirmed
    val reverted =
        runCatching {
            service
                .putRecord(
                    PutRecordRequest(
                        repo = repo,
                        collection = Nsid(KAGARI_POST_COLLECTION),
                        rkey = rkey,
                        record = record.value.bskyJson(),
                        swapRecord = written.cid,
                    ),
                ).requireSuccess()
        }
    return if (reverted.isSuccess) KagariPostEditFailure.Rejected else KagariPostEditFailure.RevertFailed
}

internal suspend fun BlueskyService.kagariPostView(uri: String): PostView =
    getPosts(GetPostsQueryParams(persistentListOf(AtUri(uri))))
        .requireSuccess()
        .posts
        .first()

private suspend fun BlueskyService.kagariOwnPostRecord(
    accountKey: MicroBlogKey,
    uri: String,
): KagariRecord<JsonObject> {
    val record =
        kagariGetRecordWithCid(Did(did = accountKey.id), KAGARI_POST_COLLECTION, RKey(uri.substringAfterLast('/')))
            ?: error("post not found")
    return KagariRecord(record.value.decodeAs<JsonObject>(), record.cid)
}

internal class KagariAltSlot(
    val alt: String,
    val isVideo: Boolean,
)

internal fun kagariAltSlots(record: JsonObject): List<KagariAltSlot> =
    buildList {
        record["embed"]?.kagariMapAlts { alt, owner ->
            add(KagariAltSlot(alt = alt, isVideo = "video" in owner))
            alt
        }
    }

private fun JsonElement.kagariMapAlts(onAlt: (alt: String, owner: JsonObject) -> String): JsonElement =
    when (this) {
        is JsonObject -> {
            JsonObject(
                mapValues { (key, child) ->
                    if (key == "alt" && child is JsonPrimitive && child.isString) {
                        JsonPrimitive(onAlt(child.content, this))
                    } else {
                        child.kagariMapAlts(onAlt)
                    }
                },
            )
        }

        is JsonArray -> {
            JsonArray(map { it.kagariMapAlts(onAlt) })
        }

        else -> {
            this
        }
    }

internal fun kagariEditedPostRecord(
    record: JsonObject,
    text: String,
    alts: List<String>,
): JsonObject? {
    val oldText = record.kagariString("text").orEmpty()
    val facets = record["facets"] as? JsonArray
    val movedFacets =
        facets?.let { kagariMoveFacets(it, oldText, text) ?: return null }
    val remainingAlts = alts.iterator()

    return JsonObject(
        record.mapValues { (key, value) ->
            when (key) {
                "text" -> JsonPrimitive(text)
                "facets" -> movedFacets ?: value
                "embed" -> value.kagariMapAlts { alt, _ -> if (remainingAlts.hasNext()) remainingAlts.next() else alt }
                else -> value
            }
        },
    )
}

private fun kagariMoveFacets(
    facets: JsonArray,
    oldText: String,
    newText: String,
): JsonArray? {
    val oldBytes = oldText.encodeToByteArray()
    val newBytes = newText.encodeToByteArray()
    val ranges =
        facets.map { facet ->
            val index = (facet as? JsonObject)?.kagariObject("index") ?: return null
            val start = (index["byteStart"] as? JsonPrimitive)?.intOrNull ?: return null
            val end = (index["byteEnd"] as? JsonPrimitive)?.intOrNull ?: return null
            if (start < 0 || end > oldBytes.size || start > end) return null
            start to end
        }
    val moved = arrayOfNulls<Pair<Int, Int>>(facets.size)
    var cursor = 0
    for (position in ranges.indices.sortedBy { ranges[it].first }) {
        val (start, end) = ranges[position]
        val needle = oldBytes.copyOfRange(start, end)
        val found = newBytes.kagariIndexOf(needle, cursor)
        if (found < 0) return null
        moved[position] = found to found + needle.size
        cursor = found + needle.size
    }
    return JsonArray(
        facets.mapIndexed { position, facet ->
            val (start, end) = moved[position] ?: return null
            val facetObject = facet.jsonObject
            val index = facetObject["index"]!!.jsonObject
            if (index["byteStart"]!!.jsonPrimitive.int == start && index["byteEnd"]!!.jsonPrimitive.int == end) {
                facet
            } else {
                JsonObject(
                    facetObject +
                        (
                            "index" to
                                JsonObject(
                                    index + mapOf("byteStart" to JsonPrimitive(start), "byteEnd" to JsonPrimitive(end)),
                                )
                        ),
                )
            }
        },
    )
}

private fun ByteArray.kagariIndexOf(
    needle: ByteArray,
    from: Int,
): Int {
    if (needle.isEmpty()) return from.coerceAtMost(size)
    for (i in from..size - needle.size) {
        var match = true
        for (j in needle.indices) {
            if (this[i + j] != needle[j]) {
                match = false
                break
            }
        }
        if (match) return i
    }
    return -1
}
