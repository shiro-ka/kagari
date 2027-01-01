package dev.dimension.flare.data.datasource.microblog.handler

import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.cache.connect
import dev.dimension.flare.data.database.cache.model.DbStatus
import dev.dimension.flare.data.datasource.microblog.ActionMenu
import dev.dimension.flare.data.datasource.microblog.DatabaseUpdater
import dev.dimension.flare.data.datasource.microblog.PostEvent
import dev.dimension.flare.data.datasource.microblog.UpdatePostActionMenuEvent
import dev.dimension.flare.data.repository.tryRun
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.DbAccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
public class PostEventHandler(
    private val accountType: AccountType,
    private val handler: Handler,
) : DatabaseUpdater {
    private val coroutineScope: CoroutineScope by koinInject()
    private val database: CacheDatabase by koinInject()
    private val dbAccountType = accountType as DbAccountType

    public interface Handler {
        public suspend fun handle(
            event: PostEvent,
            updater: DatabaseUpdater,
        )
    }

    public fun handleEvent(event: PostEvent) {
        coroutineScope.launch {
            val originalData =
                database
                    .statusDao()
                    .get(
                        statusKey = event.postKey,
                        accountType = dbAccountType,
                    ).firstOrNull()
                    ?.content
            if (event is UpdatePostActionMenuEvent && originalData is UiTimelineV2.Post) {
                val updatedData =
                    originalData.copy(
                        actions =
                            findAndReplaceActionMenu(
                                actions = originalData.actions,
                                newActionMenu = event.nextActionMenu(),
                            ),
                    )
                database.statusDao().update(
                    statusKey = event.postKey,
                    accountType = dbAccountType,
                    content = updatedData,
                    renderHash = updatedData.renderHash,
                    text = updatedData.searchText,
                )
            }
            if (event is PostEvent.PollEvent && originalData is UiTimelineV2.Post) {
                val updatedData =
                    originalData.copy(
                        poll =
                            originalData.poll?.copy(
                                ownVotes = event.options,
                                options =
                                    originalData.poll.options
                                        .mapIndexed { index, option ->
                                            if (event.options.contains(index)) {
                                                option.copy(
                                                    votesCount =
                                                        option.votesCount.plus(
                                                            1,
                                                        ),
                                                )
                                            } else {
                                                option
                                            }
                                        }.toImmutableList(),
                            ),
                    )
                database.statusDao().update(
                    statusKey = event.postKey,
                    accountType = dbAccountType,
                    content = updatedData,
                    renderHash = updatedData.renderHash,
                    text = updatedData.searchText,
                )
            }
            tryRun {
                handler.handle(
                    event = event,
                    updater = this@PostEventHandler,
                )
            }.onFailure {
                // revert cache to original data if handling fails
                if (originalData != null) {
                    updateCache(event.postKey) { current -> revertFailed(event, originalData, current) }
                }
            }
        }
    }

    public override suspend fun deleteFromCache(postKey: MicroBlogKey) {
        database.connect {
            database.pagingTimelineDao().deleteStatus(
                accountType = dbAccountType,
                statusId = DbStatus.createId(dbAccountType, postKey),
            )
            database.pagingTimelineDao().kagariDeleteReposts(DbStatus.createId(dbAccountType, postKey))
            database.statusDao().delete(
                statusKey = postKey,
                accountType = dbAccountType,
            )
        }
    }

    public override suspend fun updateCache(
        postKey: MicroBlogKey,
        update: suspend (UiTimelineV2) -> UiTimelineV2,
    ) {
        database.connect {
            val currentData =
                database
                    .statusDao()
                    .get(
                        statusKey = postKey,
                        accountType = dbAccountType,
                    ).firstOrNull()
                    ?.content
            if (currentData != null) {
                val updatedData = update(currentData)
                database.statusDao().update(
                    statusKey = postKey,
                    accountType = dbAccountType,
                    content = updatedData,
                    renderHash = updatedData.renderHash,
                    text = updatedData.searchText,
                )
            }
        }
    }

    public override suspend fun updateActionMenu(
        postKey: MicroBlogKey,
        newActionMenu: ActionMenu.Item,
    ) {
        database.connect {
            val currentData =
                database
                    .statusDao()
                    .get(
                        statusKey = postKey,
                        accountType = dbAccountType,
                    ).firstOrNull()
                    ?.content
            if (currentData != null && currentData is UiTimelineV2.Post) {
                val updatedData =
                    currentData.copy(
                        actions =
                            findAndReplaceActionMenu(
                                actions = currentData.actions,
                                newActionMenu = newActionMenu,
                            ),
                    )
                database.statusDao().update(
                    statusKey = postKey,
                    accountType = dbAccountType,
                    content = updatedData,
                    renderHash = updatedData.renderHash,
                    text = updatedData.searchText,
                )
            }
        }
    }

    private fun revertFailed(
        event: PostEvent,
        original: UiTimelineV2,
        current: UiTimelineV2,
    ): UiTimelineV2 {
        if (original !is UiTimelineV2.Post || current !is UiTimelineV2.Post) return original
        if (event !is UpdatePostActionMenuEvent && event !is PostEvent.PollEvent) return original
        val failedKey = (event as? UpdatePostActionMenuEvent)?.nextActionMenu()?.updateKey
        val originalItem = failedKey?.let { key -> findActionMenu(original.actions, key) }
        return current.copy(
            actions = if (originalItem != null) findAndReplaceActionMenu(current.actions, originalItem) else current.actions,
            poll = if (event is PostEvent.PollEvent) original.poll else current.poll,
            emojiReactions = if (event is PostEvent.Misskey.React) original.emojiReactions else current.emojiReactions,
        )
    }

    private fun findActionMenu(
        actions: List<ActionMenu>,
        updateKey: String,
    ): ActionMenu.Item? =
        actions.firstNotNullOfOrNull { menu ->
            when (menu) {
                is ActionMenu.Item -> {
                    menu.takeIf { updateKey.isNotEmpty() && menu.updateKey == updateKey }
                }

                is ActionMenu.Group -> {
                    menu.displayItem.takeIf { updateKey.isNotEmpty() && menu.displayItem.updateKey == updateKey }
                        ?: findActionMenu(menu.actions, updateKey)
                }

                ActionMenu.Divider -> {
                    null
                }
            }
        }

    private fun findAndReplaceActionMenu(
        actions: ImmutableList<ActionMenu>,
        newActionMenu: ActionMenu.Item,
    ): ImmutableList<ActionMenu> =
        actions
            .map {
                if (it is ActionMenu.Item && it.updateKey.isNotEmpty() && it.updateKey == newActionMenu.updateKey) {
                    newActionMenu
                } else if (it is ActionMenu.Group) {
                    val updatedDisplayItem =
                        if (it.displayItem.updateKey.isNotEmpty() && it.displayItem.updateKey == newActionMenu.updateKey) {
                            newActionMenu
                        } else {
                            it.displayItem
                        }
                    it.copy(
                        displayItem = updatedDisplayItem,
                        actions = findAndReplaceActionMenu(it.actions, newActionMenu),
                    )
                } else {
                    it
                }
            }.toImmutableList()
}
