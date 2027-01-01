package dev.dimension.flare.data.datasource.bluesky

import app.bsky.graph.GetListBlocksQueryParams
import app.bsky.graph.GetListMutesQueryParams
import app.bsky.graph.GetListQueryParams
import app.bsky.graph.GetListsQueryParams
import app.bsky.graph.ListView
import app.bsky.graph.Listblock
import app.bsky.graph.MuteActorListRequest
import app.bsky.graph.Token
import app.bsky.graph.UnmuteActorListRequest
import com.atproto.repo.CreateRecordRequest
import com.atproto.repo.DeleteRecordRequest
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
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

public data class KagariModListSummary(
    val uri: String,
    val name: String,
    val avatar: String?,
    val creatorHandle: String,
    val muted: Boolean,
    val blocked: Boolean,
    val mine: Boolean = false,
)

public data class KagariModListDetail(
    val uri: String,
    val name: String,
    val description: String?,
    val avatar: String?,
    val creator: UiProfile,
    val memberCount: Long,
    val muted: Boolean,
    val blocked: Boolean,
    val members: List<UiProfile>,
    val mine: Boolean = false,
)

internal suspend fun BlueskyService.kagariLoadModList(
    accountKey: MicroBlogKey,
    uri: String,
): KagariModListDetail {
    val members = mutableListOf<UiProfile>()
    var list: ListView? = null
    var cursor: String? = null
    do {
        val page =
            getList(GetListQueryParams(list = AtUri(uri), limit = 100, cursor = cursor))
                .requireSuccess()
        list = page.list
        page.items.forEach { item -> members += item.subject.render(accountKey) }
        cursor = page.cursor?.takeIf { page.items.isNotEmpty() }
    } while (cursor != null && members.size < KAGARI_MOD_LIST_MEMBER_LIMIT)
    val view = requireNotNull(list)
    return KagariModListDetail(
        uri = view.uri.atUri,
        name = view.name,
        description = view.description?.takeIf { it.isNotBlank() },
        avatar = view.avatar?.uri,
        creator = view.creator.render(accountKey),
        memberCount = view.listItemCount ?: members.size.toLong(),
        muted = view.viewer?.muted == true,
        blocked = view.viewer?.blocked != null,
        members = members,
        mine = view.creator.did.did == accountKey.id,
    )
}

internal suspend fun BlueskyService.kagariLoadSubscribedModLists(accountKey: MicroBlogKey): List<KagariModListSummary> {
    val own = mutableListOf<ListView>()
    var ownCursor: String? = null
    do {
        val page =
            getLists(GetListsQueryParams(actor = Did(accountKey.id), limit = 100, cursor = ownCursor))
                .requireSuccess()
        own += page.lists.filter { it.purpose == Token.Modlist }
        ownCursor = page.cursor?.takeIf { page.lists.isNotEmpty() }
    } while (ownCursor != null && own.size < KAGARI_MOD_LIST_MEMBER_LIMIT)
    val muted = mutableListOf<ListView>()
    var cursor: String? = null
    do {
        val page = getListMutes(GetListMutesQueryParams(limit = 100, cursor = cursor)).requireSuccess()
        muted += page.lists
        cursor = page.cursor?.takeIf { page.lists.isNotEmpty() }
    } while (cursor != null && muted.size < KAGARI_MOD_LIST_MEMBER_LIMIT)
    val blocked = mutableListOf<ListView>()
    cursor = null
    do {
        val page = getListBlocks(GetListBlocksQueryParams(limit = 100, cursor = cursor)).requireSuccess()
        blocked += page.lists
        cursor = page.cursor?.takeIf { page.lists.isNotEmpty() }
    } while (cursor != null && blocked.size < KAGARI_MOD_LIST_MEMBER_LIMIT)
    return (own + blocked + muted)
        .distinctBy { it.uri.atUri }
        .map { view ->
            KagariModListSummary(
                uri = view.uri.atUri,
                name = view.name,
                avatar = view.avatar?.uri,
                creatorHandle = view.creator.handle.handle,
                muted = view.viewer?.muted == true,
                blocked = view.viewer?.blocked != null,
                mine = view.creator.did.did == accountKey.id,
            )
        }
}

internal suspend fun BlueskyService.kagariCreateModList(
    accountKey: MicroBlogKey,
    name: String,
    description: String?,
): String =
    createRecord(
        CreateRecordRequest(
            repo = Did(did = accountKey.id),
            collection = Nsid(KAGARI_MOD_LIST_COLLECTION),
            record =
                buildJsonObject {
                    put("\$type", KAGARI_MOD_LIST_COLLECTION)
                    put("purpose", "app.bsky.graph.defs#modlist")
                    put("name", name)
                    description?.let { put("description", it) }
                    put("createdAt", Clock.System.now().toString())
                }.bskyJson(),
        ),
    ).requireSuccess().uri.atUri

internal suspend fun BlueskyService.kagariUpdateModList(
    accountKey: MicroBlogKey,
    uri: String,
    name: String,
    description: String?,
) {
    val repo = Did(did = accountKey.id)
    val rkey = RKey(uri.substringAfterLast('/'))
    val stored = requireNotNull(kagariGetRecordWithCid(repo, KAGARI_MOD_LIST_COLLECTION, rkey))
    val list = stored.value.decodeAs<JsonObject>().toMutableMap()
    list["name"] = JsonPrimitive(name)
    if (JsonObject(list).kagariString("description") != description) list.remove("descriptionFacets")
    if (description == null) list.remove("description") else list["description"] = JsonPrimitive(description)
    kagariPutRecord(repo, KAGARI_MOD_LIST_COLLECTION, rkey, JsonObject(list).bskyJson(), stored.cid)
}

internal suspend fun BlueskyService.kagariDeleteModList(
    accountKey: MicroBlogKey,
    uri: String,
) {
    kagariDeleteRecord(Did(did = accountKey.id), KAGARI_MOD_LIST_COLLECTION, RKey(uri.substringAfterLast('/')))
}

internal suspend fun BlueskyService.kagariSetModListMuted(
    uri: String,
    muted: Boolean,
) {
    if (muted) {
        muteActorList(MuteActorListRequest(list = AtUri(uri))).requireSuccess()
    } else {
        unmuteActorList(UnmuteActorListRequest(list = AtUri(uri))).requireSuccess()
    }
}

internal suspend fun BlueskyService.kagariSetModListBlocked(
    accountKey: MicroBlogKey,
    uri: String,
    blocked: Boolean,
) {
    if (blocked) {
        createRecord(
            CreateRecordRequest(
                repo = Did(did = accountKey.id),
                collection = Nsid("app.bsky.graph.listblock"),
                record = Listblock(subject = AtUri(uri), createdAt = Clock.System.now()).bskyJson(),
            ),
        ).requireSuccess()
    } else {
        val record =
            getList(GetListQueryParams(list = AtUri(uri), limit = 1))
                .requireSuccess()
                .list
                .viewer
                ?.blocked
                ?.atUri ?: return
        deleteRecord(
            DeleteRecordRequest(
                repo = Did(did = accountKey.id),
                collection = Nsid("app.bsky.graph.listblock"),
                rkey = RKey(record.substringAfterLast('/')),
            ),
        ).requireSuccess()
    }
}

private const val KAGARI_MOD_LIST_MEMBER_LIMIT = 1000

private const val KAGARI_MOD_LIST_COLLECTION = "app.bsky.graph.list"
