package dev.dimension.flare.data.datasource.bluesky

import app.bsky.graph.GetListBlocksQueryParams
import app.bsky.graph.GetListMutesQueryParams
import app.bsky.graph.GetListQueryParams
import app.bsky.graph.Listblock
import app.bsky.graph.ListView
import app.bsky.graph.MuteActorListRequest
import app.bsky.graph.UnmuteActorListRequest
import com.atproto.repo.CreateRecordRequest
import com.atproto.repo.DeleteRecordRequest
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.model.mapper.render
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
                .requireResponse()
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
    )
}

internal suspend fun BlueskyService.kagariLoadSubscribedModLists(): List<KagariModListSummary> {
    val muted = mutableListOf<ListView>()
    var cursor: String? = null
    do {
        val page = getListMutes(GetListMutesQueryParams(limit = 100, cursor = cursor)).requireResponse()
        muted += page.lists
        cursor = page.cursor?.takeIf { page.lists.isNotEmpty() }
    } while (cursor != null && muted.size < KAGARI_MOD_LIST_MEMBER_LIMIT)
    val blocked = mutableListOf<ListView>()
    cursor = null
    do {
        val page = getListBlocks(GetListBlocksQueryParams(limit = 100, cursor = cursor)).requireResponse()
        blocked += page.lists
        cursor = page.cursor?.takeIf { page.lists.isNotEmpty() }
    } while (cursor != null && blocked.size < KAGARI_MOD_LIST_MEMBER_LIMIT)
    return (blocked + muted)
        .distinctBy { it.uri.atUri }
        .map { view ->
            KagariModListSummary(
                uri = view.uri.atUri,
                name = view.name,
                avatar = view.avatar?.uri,
                creatorHandle = view.creator.handle.handle,
                muted = view.viewer?.muted == true,
                blocked = view.viewer?.blocked != null,
            )
        }
}

internal suspend fun BlueskyService.kagariSetModListMuted(
    uri: String,
    muted: Boolean,
) {
    if (muted) {
        muteActorList(MuteActorListRequest(list = AtUri(uri))).requireResponse()
    } else {
        unmuteActorList(UnmuteActorListRequest(list = AtUri(uri))).requireResponse()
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
        ).requireResponse()
    } else {
        val record =
            getList(GetListQueryParams(list = AtUri(uri), limit = 1))
                .requireResponse()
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
        ).requireResponse()
    }
}

private const val KAGARI_MOD_LIST_MEMBER_LIMIT = 1000
