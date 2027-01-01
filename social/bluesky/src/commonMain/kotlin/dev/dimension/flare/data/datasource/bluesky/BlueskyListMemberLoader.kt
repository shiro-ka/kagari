package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.GetProfileQueryParams
import app.bsky.graph.GetListQueryParams
import app.bsky.graph.GetListsQueryParams
import app.bsky.graph.Listitem
import com.atproto.repo.CreateRecordRequest
import com.atproto.repo.DeleteRecordRequest
import com.atproto.repo.ListRecordsQueryParams
import dev.dimension.flare.data.datasource.microblog.loader.ListMemberLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiList
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.model.mapper.render
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import sh.christian.ozone.api.AtUri
import sh.christian.ozone.api.Did
import sh.christian.ozone.api.Nsid
import sh.christian.ozone.api.RKey
import kotlin.time.Clock

internal class BlueskyListMemberLoader(
    private val getService: suspend () -> BlueskyService,
    private val accountKey: MicroBlogKey,
) : ListMemberLoader {
    private val kagariItemsLock = Mutex()
    private var kagariItems: MutableMap<Pair<String, String>, MutableList<String>>? = null

    override suspend fun loadMembers(
        pageSize: Int,
        request: PagingRequest,
        listId: String,
    ): PagingResult<UiProfile> {
        val service = getService()
        val cursor =
            when (request) {
                is PagingRequest.Append -> request.nextKey
                is PagingRequest.Refresh -> {
                    kagariItemsLock.withLock { kagariItems = null }
                    null
                }
                is PagingRequest.Prepend -> return PagingResult()
            }
        val response =
            service
                .getList(
                    params =
                        GetListQueryParams(
                            list = AtUri(listId),
                            cursor = cursor,
                            limit = pageSize.toLong(),
                        ),
                ).requireSuccess()
        val users =
            response.items
                .map {
                    it.subject.render(accountKey)
                }
        return PagingResult(
            data = users,
            nextKey = response.cursor,
        )
    }

    override suspend fun addMember(
        listId: String,
        userKey: MicroBlogKey,
    ): UiProfile {
        val service = getService()
        val user =
            service
                .getProfile(GetProfileQueryParams(actor = Did(did = userKey.id)))
                .requireSuccess()
        kagariItemsLock.withLock {
            val key = listId to userKey.id
            var items = service.kagariListItems()
            if (items[key].orEmpty().isNotEmpty()) {
                items = service.kagariReloadListItems()
                if (items[key].orEmpty().isNotEmpty()) return user.render(accountKey)
            }
            val created =
                service
                    .createRecord(
                        CreateRecordRequest(
                            repo = Did(did = accountKey.id),
                            collection = Nsid("app.bsky.graph.listitem"),
                            record =
                                app.bsky.graph
                                    .Listitem(
                                        list = AtUri(listId),
                                        subject = Did(userKey.id),
                                        createdAt = Clock.System.now(),
                                    ).bskyJson(),
                        ),
                    ).requireSuccess()
            items.getOrPut(key) { mutableListOf() } += created.uri.atUri.substringAfterLast('/')
        }
        return user.render(accountKey)
    }

    override suspend fun removeMember(
        listId: String,
        userKey: MicroBlogKey,
    ) {
        val service = getService()
        kagariItemsLock.withLock {
            val key = listId to userKey.id
            val rkeys =
                service.kagariListItems()[key]?.takeIf { it.isNotEmpty() }
                    ?: service.kagariReloadListItems()[key]
                    ?: return
            while (rkeys.isNotEmpty()) {
                service
                    .deleteRecord(
                        DeleteRecordRequest(
                            repo = Did(did = accountKey.id),
                            collection = Nsid("app.bsky.graph.listitem"),
                            rkey = RKey(rkeys.first()),
                        ),
                    ).requireSuccess()
                rkeys.removeAt(0)
            }
        }
    }

    private suspend fun BlueskyService.kagariListItems(): MutableMap<Pair<String, String>, MutableList<String>> =
        kagariItems ?: kagariReloadListItems()

    private suspend fun BlueskyService.kagariReloadListItems(): MutableMap<Pair<String, String>, MutableList<String>> =
        kagariReadListItems().also { kagariItems = it }

    private suspend fun BlueskyService.kagariReadListItems(): MutableMap<Pair<String, String>, MutableList<String>> {
        val items = mutableMapOf<Pair<String, String>, MutableList<String>>()
        var cursor: String? = null
        do {
            val response =
                listRecords(
                    params =
                        ListRecordsQueryParams(
                            repo = Did(did = accountKey.id),
                            collection = Nsid("app.bsky.graph.listitem"),
                            limit = 100,
                            cursor = cursor,
                        ),
                ).requireSuccess()
            response.records.forEach {
                val item: Listitem = it.value.decodeAs()
                items.getOrPut(item.list.atUri to item.subject.did) { mutableListOf() } +=
                    it.uri.atUri.substringAfterLast('/')
            }
            cursor = response.cursor
        } while (cursor != null && response.records.isNotEmpty())
        return items
    }

    override suspend fun loadUserLists(
        pageSize: Int,
        request: PagingRequest,
        userKey: MicroBlogKey,
    ): PagingResult<UiList> {
        if (request is PagingRequest.Prepend) {
            return PagingResult()
        }
        // Bluesky doesn't have an endpoint to get lists a user is in, so we have to iterate through all lists
        // Since we can't easily pagination this, we will load everything at once for the first page
        if (request is PagingRequest.Append) {
            return PagingResult(nextKey = null)
        }

        val service = getService()
        kagariItemsLock.withLock { kagariItems = null }
        var cursor: String? = null
        val lists = mutableListOf<UiList.List>()
        val allLists =
            service
                .getLists(
                    params =
                        GetListsQueryParams(
                            actor = Did(did = accountKey.id),
                            limit = 100,
                        ),
                ).requireSuccess()
                .lists
                .map {
                    it.render(accountKey)
                }
        while (true) {
            val response =
                service
                    .listRecords(
                        params =
                            ListRecordsQueryParams(
                                repo = Did(did = accountKey.id),
                                collection = Nsid("app.bsky.graph.listitem"),
                                limit = 100,
                                cursor = cursor,
                            ),
                    ).requireSuccess()
            lists.addAll(
                response.records
                    .filter {
                        val item: Listitem = it.value.decodeAs()
                        item.subject.did == userKey.id
                    }.mapNotNull {
                        val item: Listitem = it.value.decodeAs()
                        allLists.firstOrNull { list -> list.id == item.list.atUri }
                    },
            )
            cursor = response.cursor
            if (cursor == null) {
                break
            }
        }
        return PagingResult(
            data = lists,
            nextKey = null,
        )
    }
}
