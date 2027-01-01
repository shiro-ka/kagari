package dev.dimension.flare.data.datasource.bluesky

import app.bsky.graph.Follow
import app.bsky.graph.GetListQueryParams
import app.bsky.graph.GetStarterPackQueryParams
import app.bsky.graph.Listitem
import com.atproto.repo.CreateRecordRequest
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiList
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.model.mapper.render
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import sh.christian.ozone.api.AtUri
import sh.christian.ozone.api.Did
import sh.christian.ozone.api.Nsid
import sh.christian.ozone.api.RKey
import kotlin.time.Clock

public data class KagariStarterPackMember(
    val profile: UiProfile,
    val following: Boolean,
)

public data class KagariStarterPackDetail(
    val name: String,
    val description: String?,
    val creator: UiProfile,
    val feeds: List<UiList.Feed>,
    val members: List<KagariStarterPackMember>,
    val listUri: String? = null,
    val mine: Boolean = false,
    val listProfiles: List<UiProfile> = emptyList(),
)

internal suspend fun BlueskyService.kagariLoadStarterPack(
    accountKey: MicroBlogKey,
    uri: String,
): KagariStarterPackDetail {
    val pack =
        getStarterPack(GetStarterPackQueryParams(starterPack = AtUri(uri)))
            .requireSuccess()
            .starterPack
    val record = runCatching { pack.record.decodeAs<JsonObject>() }.getOrNull()
    val members = mutableListOf<KagariStarterPackMember>()
    val listUri = pack.list?.uri
    if (listUri != null) {
        var cursor: String? = null
        do {
            val page =
                getList(GetListQueryParams(list = listUri, limit = 100, cursor = cursor))
                    .requireSuccess()
            page.items.forEach { item ->
                members +=
                    KagariStarterPackMember(
                        profile = item.subject.render(accountKey),
                        following = item.subject.viewer?.following != null,
                    )
            }
            cursor = page.cursor?.takeIf { page.items.isNotEmpty() }
        } while (cursor != null && members.size < 1000)
    }
    return KagariStarterPackDetail(
        name = record?.kagariString("name") ?: pack.creator.handle.handle,
        description = record?.kagariString("description"),
        creator = pack.creator.render(accountKey),
        feeds = pack.feeds.orEmpty().map { it.render(accountKey) },
        members = members.filter { it.profile.key != accountKey },
        listUri = listUri?.atUri,
        mine = pack.creator.did.did == accountKey.id,
        listProfiles = members.map { it.profile },
    )
}

internal suspend fun BlueskyService.kagariFollow(
    accountKey: MicroBlogKey,
    userKey: MicroBlogKey,
) {
    createRecord(
        CreateRecordRequest(
            repo = Did(did = accountKey.id),
            collection = Nsid("app.bsky.graph.follow"),
            record =
                Follow(
                    subject = Did(userKey.id),
                    createdAt = Clock.System.now(),
                ).bskyJson(),
        ),
    ).requireSuccess()
}

internal suspend fun BlueskyService.kagariCreateStarterPack(
    accountKey: MicroBlogKey,
    name: String,
    description: String?,
): String {
    val repo = Did(did = accountKey.id)
    val now = Clock.System.now()
    val list =
        createRecord(
            CreateRecordRequest(
                repo = repo,
                collection = Nsid(KAGARI_LIST_COLLECTION),
                record =
                    buildJsonObject {
                        put("\$type", KAGARI_LIST_COLLECTION)
                        put("purpose", "app.bsky.graph.defs#referencelist")
                        put("name", name)
                        put("createdAt", now.toString())
                    }.bskyJson(),
            ),
        ).requireSuccess().uri
    var item: AtUri? = null
    try {
        item =
            createRecord(
                CreateRecordRequest(
                    repo = repo,
                    collection = Nsid("app.bsky.graph.listitem"),
                    record = Listitem(subject = repo, list = list, createdAt = now).bskyJson(),
                ),
            ).requireSuccess().uri
        return createRecord(
            CreateRecordRequest(
                repo = repo,
                collection = Nsid(KAGARI_STARTER_PACK_COLLECTION),
                record =
                    buildJsonObject {
                        put("\$type", KAGARI_STARTER_PACK_COLLECTION)
                        put("name", name)
                        description?.let { put("description", it) }
                        put("list", list.atUri)
                        put("createdAt", now.toString())
                    }.bskyJson(),
            ),
        ).requireSuccess().uri.atUri
    } catch (cause: Exception) {
        item?.let { uri ->
            runCatching { kagariDeleteRecord(repo, "app.bsky.graph.listitem", RKey(uri.atUri.substringAfterLast('/'))) }
        }
        runCatching { kagariDeleteRecord(repo, KAGARI_LIST_COLLECTION, RKey(list.atUri.substringAfterLast('/'))) }
        throw cause
    }
}

internal suspend fun BlueskyService.kagariUpdateStarterPack(
    accountKey: MicroBlogKey,
    uri: String,
    name: String,
    description: String?,
) {
    val repo = Did(did = accountKey.id)
    val rkey = RKey(uri.substringAfterLast('/'))
    val stored =
        requireNotNull(kagariGetRecordWithCid(repo, KAGARI_STARTER_PACK_COLLECTION, rkey))
    val pack = stored.value.decodeAs<JsonObject>().toMutableMap()
    pack["name"] = JsonPrimitive(name)
    if (JsonObject(pack).kagariString("description") != description) pack.remove("descriptionFacets")
    if (description == null) pack.remove("description") else pack["description"] = JsonPrimitive(description)
    pack["updatedAt"] = JsonPrimitive(Clock.System.now().toString())
    kagariPutRecord(repo, KAGARI_STARTER_PACK_COLLECTION, rkey, JsonObject(pack).bskyJson(), stored.cid)
    val listRkey = JsonObject(pack).kagariString("list")?.substringAfterLast('/')?.let(::RKey) ?: return
    val storedList = kagariGetRecordWithCid(repo, KAGARI_LIST_COLLECTION, listRkey) ?: return
    val list = storedList.value.decodeAs<JsonObject>().toMutableMap()
    list["name"] = JsonPrimitive(name)
    kagariPutRecord(repo, KAGARI_LIST_COLLECTION, listRkey, JsonObject(list).bskyJson(), storedList.cid)
}

internal suspend fun BlueskyService.kagariDeleteStarterPack(
    accountKey: MicroBlogKey,
    uri: String,
) {
    val repo = Did(did = accountKey.id)
    val rkey = RKey(uri.substringAfterLast('/'))
    val listRkey =
        kagariGetRecordWithCid(repo, KAGARI_STARTER_PACK_COLLECTION, rkey)
            ?.value
            ?.decodeAs<JsonObject>()
            ?.kagariString("list")
            ?.substringAfterLast('/')
    kagariDeleteRecord(repo, KAGARI_STARTER_PACK_COLLECTION, rkey)
    if (listRkey != null) kagariDeleteRecord(repo, KAGARI_LIST_COLLECTION, RKey(listRkey))
}

private const val KAGARI_STARTER_PACK_COLLECTION = "app.bsky.graph.starterpack"
private const val KAGARI_LIST_COLLECTION = "app.bsky.graph.list"
