package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.PreferencesUnion
import app.bsky.actor.PutPreferencesRequest
import com.atproto.repo.DeleteRecordRequest
import com.atproto.repo.GetRecordQueryParams
import com.atproto.repo.PutRecordRequest
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.data.platform.BLUESKY_PLATFORM_ID
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import sh.christian.ozone.api.Cid
import sh.christian.ozone.api.Did
import sh.christian.ozone.api.Nsid
import sh.christian.ozone.api.RKey
import sh.christian.ozone.api.model.JsonContent
import sh.christian.ozone.api.response.AtpResponse

public fun kagariIsBluesky(platformId: String): Boolean = platformId == BLUESKY_PLATFORM_ID

internal class KagariAccountCache<T : Any> {
    private val values = MutableStateFlow<Map<MicroBlogKey, T>>(emptyMap())

    val flow: StateFlow<Map<MicroBlogKey, T>> get() = values

    operator fun get(accountKey: MicroBlogKey): T? = values.value[accountKey]

    fun put(
        accountKey: MicroBlogKey,
        value: T,
    ) {
        values.update { it + (accountKey to value) }
    }

    fun restore(stored: Map<MicroBlogKey, T>) {
        values.update { stored + it }
    }
}

internal suspend inline fun <reified T : PreferencesUnion> BlueskyService.kagariPreferences(): List<T> =
    getPreferences()
        .requireSuccess()
        .preferences
        .filterIsInstance<T>()

private val kagariPreferencesLocks = MutableStateFlow<Map<MicroBlogKey, Mutex>>(emptyMap())

internal suspend fun <R> BlueskyService.kagariEditPreferences(
    accountKey: MicroBlogKey,
    edit: (List<PreferencesUnion>) -> List<PreferencesUnion>,
    saved: (List<PreferencesUnion>) -> R,
): R =
    kagariPreferencesLocks
        .updateAndGet { if (accountKey in it) it else it + (accountKey to Mutex()) }
        .getValue(accountKey)
        .withLock {
            val next = edit(getPreferences().requireSuccess().preferences)
            putPreferences(PutPreferencesRequest(preferences = next.toImmutableList())).requireSuccess()
            saved(next)
        }

internal suspend inline fun <reified T : PreferencesUnion> BlueskyService.kagariReplacePreference(
    accountKey: MicroBlogKey,
    pref: T,
) {
    kagariEditPreferences(
        accountKey,
        edit = { preferences -> preferences.filterNot { it is T } + pref },
        saved = {},
    )
}

internal class KagariRecord<T>(
    val value: T,
    val cid: Cid?,
)

internal suspend fun BlueskyService.kagariGetRecordWithCid(
    repo: Did,
    collection: String,
    rkey: RKey,
): KagariRecord<JsonContent>? =
    when (val response = getRecord(GetRecordQueryParams(repo = repo, collection = Nsid(collection), rkey = rkey))) {
        is AtpResponse.Success -> KagariRecord(response.response.value, response.response.cid)
        is AtpResponse.Failure ->
            if (response.error?.error == "RecordNotFound") {
                null
            } else {
                throw response.asException()
            }
    }

internal suspend fun BlueskyService.kagariPutRecord(
    repo: Did,
    collection: String,
    rkey: RKey,
    record: JsonContent,
    swapRecord: Cid? = null,
) {
    putRecord(
        PutRecordRequest(
            repo = repo,
            collection = Nsid(collection),
            rkey = rkey,
            record = record,
            swapRecord = swapRecord,
        ),
    ).requireSuccess()
}

internal suspend fun BlueskyService.kagariDeleteRecord(
    repo: Did,
    collection: String,
    rkey: RKey,
    swapRecord: Cid? = null,
) {
    val response = deleteRecord(DeleteRecordRequest(repo = repo, collection = Nsid(collection), rkey = rkey, swapRecord = swapRecord))
    if (response is AtpResponse.Failure) throw response.asException()
}

private const val KAGARI_PROFILE_COLLECTION = "app.bsky.actor.profile"

internal suspend fun BlueskyService.kagariProfileRecordWithCid(repo: Did): KagariRecord<JsonObject> =
    kagariGetRecordWithCid(repo, KAGARI_PROFILE_COLLECTION, RKey("self"))
        ?.let { KagariRecord(it.value.decodeAs<JsonObject>(), it.cid) }
        ?: KagariRecord(buildJsonObject { put("\$type", KAGARI_PROFILE_COLLECTION) }, null)

internal suspend fun BlueskyService.kagariProfileRecord(repo: Did): JsonObject = kagariProfileRecordWithCid(repo).value

internal suspend fun BlueskyService.kagariPutProfileRecord(
    repo: Did,
    record: JsonObject,
    swapRecord: Cid? = null,
) {
    kagariPutRecord(repo, KAGARI_PROFILE_COLLECTION, RKey("self"), record.bskyJson(), swapRecord)
}

internal fun JsonObject.kagariString(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

internal fun JsonObject.kagariObject(key: String): JsonObject? = this[key] as? JsonObject

internal fun JsonContent.kagariIsReply(): Boolean = runCatching { decodeAs<JsonObject>().kagariObject("reply") != null }.getOrDefault(false)

internal fun JsonContent.kagariReplyRootUri(): String? =
    decodeAs<JsonObject>()
        .kagariObject("reply")
        ?.kagariObject("root")
        ?.kagariString("uri")

internal fun JsonContent.kagariStarterPackName(): String? = runCatching { decodeAs<JsonObject>().kagariString("name") }.getOrNull()

internal fun JsonContent.kagariStarterPackDescription(): String? =
    runCatching { decodeAs<JsonObject>().kagariString("description") }.getOrNull()
