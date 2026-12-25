package dev.dimension.flare.ui.presenter

import androidx.paging.PagingData
import androidx.room3.Room
import app.cash.molecule.RecompositionMode
import app.cash.molecule.moleculeFlow
import dev.dimension.flare.common.Cacheable
import dev.dimension.flare.common.InAppNotification
import dev.dimension.flare.common.Message
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.createTestFileSystem
import dev.dimension.flare.createTestRootPath
import dev.dimension.flare.data.database.app.AppDatabase
import dev.dimension.flare.data.database.app.model.DraftTargetStatus
import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.createDatabaseDriver
import dev.dimension.flare.data.datasource.microblog.ComposeConfig
import dev.dimension.flare.data.datasource.microblog.ComposeData
import dev.dimension.flare.data.datasource.microblog.ComposeDataSource
import dev.dimension.flare.data.datasource.microblog.ComposeType
import dev.dimension.flare.data.datasource.microblog.DataSourceCapabilityProvider
import dev.dimension.flare.data.datasource.microblog.DataSourceCapabilitySet
import dev.dimension.flare.data.datasource.microblog.DirectMessageDataSource
import dev.dimension.flare.data.datasource.microblog.KagariPostedRef
import dev.dimension.flare.data.datasource.microblog.MicroblogDataSource
import dev.dimension.flare.data.datasource.microblog.NotificationCapability
import dev.dimension.flare.data.datasource.microblog.ProfileCapability
import dev.dimension.flare.data.datasource.microblog.ProfileTab
import dev.dimension.flare.data.datasource.microblog.UnavailableMicroblogDataSource
import dev.dimension.flare.data.datasource.microblog.datasource.ArticleDataSource
import dev.dimension.flare.data.datasource.microblog.datasource.GalleryDataSource
import dev.dimension.flare.data.datasource.microblog.datasource.GalleryDetail
import dev.dimension.flare.data.datasource.microblog.datasource.GalleryOrientation
import dev.dimension.flare.data.datasource.microblog.datasource.NotificationDataSource
import dev.dimension.flare.data.datasource.microblog.datasource.UserDataSource
import dev.dimension.flare.data.datasource.microblog.handler.NotificationHandler
import dev.dimension.flare.data.datasource.microblog.handler.UserHandler
import dev.dimension.flare.data.datasource.microblog.loader.NotificationLoader
import dev.dimension.flare.data.datasource.microblog.loader.UserLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.datasource.microblog.paging.RemoteLoader
import dev.dimension.flare.data.datastore.AppDataStore
import dev.dimension.flare.data.io.OkioFileStorage
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.data.repository.DraftMediaStore
import dev.dimension.flare.data.repository.DraftRepository
import dev.dimension.flare.data.repository.ProxyRepository
import dev.dimension.flare.data.repository.RepositoryAccountService
import dev.dimension.flare.data.repository.SaveDraftInput
import dev.dimension.flare.data.repository.SaveDraftTarget
import dev.dimension.flare.data.translation.NoopPreTranslationService
import dev.dimension.flare.data.translation.PreTranslationService
import dev.dimension.flare.deleteTestRootPath
import dev.dimension.flare.di.startKoin
import dev.dimension.flare.di.testSingle
import dev.dimension.flare.memoryDatabaseBuilder
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.model.PlatformDataSourceContext
import dev.dimension.flare.model.PlatformSpec
import dev.dimension.flare.testPlatformRegistry
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.UiAccount
import dev.dimension.flare.ui.model.UiArticle
import dev.dimension.flare.ui.model.UiDMItem
import dev.dimension.flare.ui.model.UiDMRoom
import dev.dimension.flare.ui.model.UiHandle
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.UiText
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.createSampleUser
import dev.dimension.flare.ui.model.fallbackString
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.model.uiArticleContentOf
import dev.dimension.flare.ui.presenter.article.ArticlePresenter
import dev.dimension.flare.ui.presenter.compose.ComposeDirectSendPhase
import dev.dimension.flare.ui.presenter.compose.ComposePresenter
import dev.dimension.flare.ui.presenter.compose.ComposeState
import dev.dimension.flare.ui.presenter.compose.ComposeUseCase
import dev.dimension.flare.ui.presenter.compose.RestoreDraftUseCase
import dev.dimension.flare.ui.presenter.compose.SaveDraftUseCase
import dev.dimension.flare.ui.presenter.compose.SendDraftUseCase
import dev.dimension.flare.ui.presenter.compose.toDraftContent
import dev.dimension.flare.ui.presenter.dm.DMConversationPresenter
import dev.dimension.flare.ui.presenter.gallery.GalleryDetailPresenter
import dev.dimension.flare.ui.presenter.home.CanComposePresenter
import dev.dimension.flare.ui.presenter.home.NotificationBadgePresenter
import dev.dimension.flare.ui.presenter.profile.ProfilePresenter
import dev.dimension.flare.ui.presenter.profile.ProfileWithUserNameAndHostPresenter
import dev.dimension.flare.ui.render.toUi
import dev.dimension.flare.ui.render.toUiPlainText
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PluginPageReloadTest {
    private val accountKey = MicroBlogKey("alice", "plugin.example")
    private val accountType = AccountType.Specific(accountKey)
    private val contentKey = MicroBlogKey("content", accountKey.host)

    @Test
    fun composerRemainsUsableAfterMissingDraftRestore() =
        withFixture {
            attach(Source("compose", canCompose = true))
            val state = observe(ComposePresenter(accountType))
            state.await { it.selectedUsers.takeSuccess()?.isNotEmpty() == true }.setText("unsent post")
            state.await { it.canSend }.loadDraft("missing-draft")
            val failed = state.await { it.loadedDraftState is UiState.Error }
            assertTrue(failed.canSend)
        }

    @Test
    fun composerFallsBackToThePlatformDefaultForUnsupportedDraftVisibility() =
        withFixture {
            attach(Source("compose", canCompose = true))
            val groupId =
                drafts.saveDraft(
                    SaveDraftInput(
                        groupId = "private-draft",
                        content = ComposeData("private draft", visibility = UiTimelineV2.Post.Visibility.SelfOnly).toDraftContent(),
                        targets = listOf(SaveDraftTarget(accountKey)),
                    ),
                )
            val state = observe(ComposePresenter(accountType))
            state.await { it.selectedUsers.takeSuccess()?.isNotEmpty() == true }.loadDraft(groupId)
            val loaded = state.await { it.loadedDraftState is UiState.Success }
            assertFalse(loaded.canSend)
            loaded.consumeLoadedDraft()
            val restored = state.await { it.loadedDraftState == null && it.canSend }
            assertEquals(null, restored.visibility)
            assertTrue(restored.allVisibilities.isEmpty())
            assertEquals(null, restored.visibilityState.takeSuccess())
        }

    @Test
    fun composerHidesVisibilityWhenSelectedAccountRangesDiffer() =
        withFixture {
            val otherKey = MicroBlogKey("bob", accountKey.host)
            val first =
                Source(
                    "first",
                    canCompose = true,
                    composeVisibility =
                        ComposeConfig.Visibility(
                            allVisibilities = persistentListOf(UiTimelineV2.Post.Visibility.Public, UiTimelineV2.Post.Visibility.SelfOnly),
                        ),
                )
            val second =
                Source(
                    "second",
                    canCompose = true,
                    sourceAccountKey = otherKey,
                    composeVisibility = ComposeConfig.Visibility(),
                )
            registry.replaceExternal(
                PLATFORM,
                object : PlatformSpec by registry.defaultGuest {
                    override val platformId = PLATFORM
                    override val isDefaultGuest = false

                    override fun createDataSource(context: PlatformDataSourceContext) =
                        if (context.accountKey ==
                            accountKey
                        ) {
                            first
                        } else {
                            second
                        }
                },
            )
            repository.addAccount(UiAccount(otherKey, PLATFORM), "credential")
            val state = observe(ComposePresenter(accountType))
            val initial = state.await { it.allVisibilities.contains(UiTimelineV2.Post.Visibility.SelfOnly) }
            initial.setText("post")
            initial.setVisibility(UiTimelineV2.Post.Visibility.SelfOnly)
            state.await { it.canSend && it.visibility == UiTimelineV2.Post.Visibility.SelfOnly }.selectAccount(otherKey)
            val mixed = state.await { it.selectedUsers.takeSuccess()?.size == 2 && it.visibility == null }
            assertTrue(mixed.canSend)
            assertTrue(mixed.allVisibilities.isEmpty())
            assertEquals(null, mixed.visibilityState.takeSuccess())
        }

    @Test
    fun directSendResendsEditedTextToAccountsThatAlreadyReceivedTheOldText() =
        withFixture {
            val otherKey = MicroBlogKey("bob", accountKey.host)
            val first = Source("first", canCompose = true)
            val second = Source("second", canCompose = true, sourceAccountKey = otherKey, failPublish = true)
            twoAccounts(first, second, otherKey)
            val state = observe(ComposePresenter(accountType))
            state.await { it.selectedUsers.takeSuccess()?.isNotEmpty() == true }.sendDirectText("typo", listOf(accountKey, otherKey))
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Error }
            assertEquals(listOf("typo"), first.published)
            second.failPublish = false
            state.value!!.sendDirectText("fixed", listOf(accountKey, otherKey))
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Success }
            assertEquals(listOf("typo", "fixed"), first.published)
            assertEquals(listOf("fixed"), second.published)
        }

    @Test
    fun directSendKeepsTheUnsentDraftWhenTheFailedAccountIsDeselected() =
        withFixture {
            val otherKey = MicroBlogKey("bob", accountKey.host)
            val first = Source("first", canCompose = true)
            val second = Source("second", canCompose = true, sourceAccountKey = otherKey, failPublish = true)
            twoAccounts(first, second, otherKey)
            val state = observe(ComposePresenter(accountType))
            state.await { it.selectedUsers.takeSuccess()?.isNotEmpty() == true }.sendDirectText("post", listOf(accountKey, otherKey))
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Error }
            drafts.visibleDrafts.first { it.size == 1 }
            state.value!!.sendDirectText("post", listOf(accountKey))
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Success }
            assertEquals(listOf("post"), first.published)
            assertEquals(1, drafts.visibleDrafts.first().size)
        }

    @Test
    fun directSendReachesTheRemainingAccountsWhenTheFirstOneFails() =
        withFixture {
            val otherKey = MicroBlogKey("bob", accountKey.host)
            val first = Source("first", canCompose = true, failPublish = true)
            val second = Source("second", canCompose = true, sourceAccountKey = otherKey)
            twoAccounts(first, second, otherKey)
            val state = observe(ComposePresenter(accountType))
            state.await { it.selectedUsers.takeSuccess()?.isNotEmpty() == true }.sendDirectText("post", listOf(accountKey, otherKey))
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Error }
            assertEquals(listOf("post"), second.published)
            first.failPublish = false
            state.value!!.sendDirectText("post", listOf(accountKey, otherKey))
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Success }
            assertEquals(listOf("post"), first.published)
            assertEquals(listOf("post"), second.published)
        }

    @Test
    fun directSendShowsNoDraftWhileSendingAndLeavesNoneAfterSuccess() =
        withFixture {
            var draftsWhileSending = -1
            val source = Source("only", canCompose = true)
            source.beforePublish = { draftsWhileSending = drafts.visibleDrafts.first().size + drafts.sendingDrafts.first().size }
            attach(source)
            val state = observe(ComposePresenter(accountType))
            state.await { it.selectedUsers.takeSuccess()?.isNotEmpty() == true }.sendDirectText("post", listOf(accountKey))
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Success }
            assertEquals(listOf("post"), source.published)
            assertEquals(0, draftsWhileSending)
            assertEquals(0, drafts.visibleDrafts.first().size)
        }

    @Test
    fun directSendResumesAThreadFromThePostThatFailed() =
        withFixture {
            val source = Source("thread", canCompose = true, threads = true, failThreadAt = 1)
            attach(source)
            val thread = """{"thread":[{"content":"two"},{"content":"three"}]}"""
            val state = observe(ComposePresenter(accountType))
            state
                .await { it.selectedUsers.takeSuccess()?.isNotEmpty() == true }
                .sendDirectText("one", listOf(accountKey), thread)
            val failed = state.await { it.directSendState.phase == ComposeDirectSendPhase.Error }
            assertEquals(1, failed.directSendState.current)
            assertEquals(3, failed.directSendState.max)
            assertEquals(listOf("one"), source.published)
            source.failThreadAt = -1
            failed.sendDirectText("one", listOf(accountKey), thread)
            state.await { it.directSendState.phase == ComposeDirectSendPhase.Success }
            assertEquals(listOf("one", "two", "three"), source.published)
            assertEquals(0, drafts.visibleDrafts.first().size)
        }

    @Test
    fun directSendingPostBecomesAFailedDraftWhenAnotherSessionStarts() =
        withFixture {
            drafts.saveDraft(
                SaveDraftInput(
                    groupId = "sending",
                    content = ComposeData("post").toDraftContent(),
                    targets = listOf(SaveDraftTarget(accountKey, status = DraftTargetStatus.SENDING)),
                ),
            )
            assertEquals(0, drafts.visibleDrafts.first().size)
            drafts.markSendingAsFailed()
            assertEquals(1, drafts.visibleDrafts.first().size)
        }

    private suspend fun Fixture.twoAccounts(
        first: Source,
        second: Source,
        otherKey: MicroBlogKey,
    ) {
        registry.replaceExternal(
            PLATFORM,
            object : PlatformSpec by registry.defaultGuest {
                override val platformId = PLATFORM
                override val isDefaultGuest = false

                override fun createDataSource(context: PlatformDataSourceContext) = if (context.accountKey == accountKey) first else second
            },
        )
        repository.addAccount(UiAccount(otherKey, PLATFORM), "credential")
    }

    private fun ComposeState.sendDirectText(
        text: String,
        accounts: List<MicroBlogKey>,
        options: String = "",
    ) = sendDirect(
        content = text,
        accountKeys = accounts,
        visibility = null,
        language = "",
        sensitive = false,
        spoilerText = null,
        localOnly = false,
        pollOptionsText = "",
        pollExpiredAfter = 0,
        pollMultiple = false,
        mediaItemsJson = "",
        kagariOptionsJson = options,
    )

    @Test
    fun composeAvailabilityFollowsPluginCapabilityReplacementAndRemoval() =
        withFixture {
            attach(Source("same metadata", canCompose = false))
            val state = observe(CanComposePresenter())
            state.await { it.canCompose.takeSuccess() == false }

            attach(Source("same metadata", canCompose = true))
            state.await { it.canCompose.takeSuccess() == true }

            attach(Source("same metadata", canCompose = false))
            state.await { it.canCompose.takeSuccess() == false }

            attach(Source("same metadata", canCompose = true))
            state.await { it.canCompose.takeSuccess() == true }
            detach()
            state.await { it.canCompose.takeSuccess() == false }
            attach(Source("same metadata", canCompose = true))
            state.await { it.canCompose.takeSuccess() == true }
        }

    @Test
    fun composeAvailabilityFollowsReloginWithoutAnAccountOrPlatformChange() =
        withFixture {
            var current: MicroblogDataSource = Source("same metadata", canCompose = false)
            registry.replaceExternal(
                PLATFORM,
                object : PlatformSpec by registry.defaultGuest {
                    override val platformId = PLATFORM
                    override val isDefaultGuest = false

                    override fun createDataSource(context: PlatformDataSourceContext) = current
                },
            )
            val state = observe(CanComposePresenter())
            state.await { it.canCompose.takeSuccess() == false }

            current = Source("same metadata", canCompose = true)
            repository.addAccount(UiAccount(accountKey, PLATFORM), "new negotiated capabilities")
            state.await { it.canCompose.takeSuccess() == true }

            current = Source("same metadata", canCompose = false)
            repository.addAccount(UiAccount(accountKey, PLATFORM), "removed compose capability")
            state.await { it.canCompose.takeSuccess() == false }
        }

    @Test
    fun openArticleAndCommentsRecoverWhenTheCapabilityReturns() =
        withFixture {
            attach(Source("first"))
            val state = observe(ArticlePresenter(accountType, contentKey))
            state.await {
                it.article.takeSuccess()?.title == "first" &&
                    it.translation?.article?.title == "first" &&
                    it.comments.firstTitle() == "first"
            }

            attach(object : MicroblogDataSource by UnavailableMicroblogDataSource {})
            state.await { it.article is UiState.Error && it.translation == null && it.comments is PagingState.Error }

            attach(Source("restored"))
            state.await {
                it.article.takeSuccess()?.title == "restored" &&
                    it.translation?.article?.title == "restored" &&
                    it.comments.firstTitle() == "restored"
            }
        }

    @Test
    fun openGalleryRecoversAfterTheDevelopmentPlatformIsReattached() =
        withFixture {
            attach(Source("first"))
            val state = observe(GalleryDetailPresenter(accountType, contentKey))
            state.await { it.detail.takeSuccess()?.title == "first" }

            detach()
            state.await { it.detail is UiState.Error }

            attach(Source("restored"))
            state.await { it.detail.takeSuccess()?.title == "restored" && it.comments.firstTitle() == "restored" }
        }

    @Test
    fun openProfileAndTabsRecoverAfterTheDevelopmentPlatformIsReattached() =
        withFixture {
            attach(Source("first"))
            val state = observe(ProfilePresenter(accountType, userKey = null))
            state.await {
                it.userState
                    .takeSuccess()
                    ?.name
                    ?.raw == "first" &&
                    it.tabs
                        .takeSuccess()
                        ?.singleOrNull()
                        ?.name
                        ?.fallbackString == "first"
            }

            detach()
            state.await { it.userState is UiState.Error }

            attach(Source("restored"))
            val restored =
                state.await {
                    it.userState
                        .takeSuccess()
                        ?.name
                        ?.raw == "restored" &&
                        it.tabs
                            .takeSuccess()
                            ?.singleOrNull()
                            ?.name
                            ?.fallbackString == "restored"
                }
            assertEquals(accountKey, restored.myAccountKey.takeSuccess())
        }

    @Test
    fun openProfileByHandleRecoversWhenTheProfileCapabilityReturns() =
        withFixture {
            attach(Source("first"))
            val state = observe(ProfileWithUserNameAndHostPresenter(accountKey.id, accountKey.host, accountType))
            state.await {
                it.user
                    .takeSuccess()
                    ?.name
                    ?.raw == "first"
            }

            detach()
            state.await { it.user is UiState.Error }

            attach(Source("restored"))
            state.await {
                it.user
                    .takeSuccess()
                    ?.name
                    ?.raw == "restored"
            }
        }

    @Test
    fun notificationBadgeFetchesFromTheReloadedSource() =
        withFixture {
            val first = Source("first", badgeCount = 1)
            attach(first)
            val state = observe(NotificationBadgePresenter(accountType, autoRefresh = false))
            state.await { it.count.takeSuccess() == 1 }

            detach()
            state.await { it.count.takeSuccess() == 0 }

            val replacement = Source("replacement", badgeCount = 2)
            attach(replacement)
            state.await { it.count.takeSuccess() == 2 }
            assertEquals(1, replacement.badgeFetches.value)
        }

    @Test
    fun legacyConversationPollingMovesToTheReloadedSource() =
        withFixture {
            val first = Source("first")
            attach(requireNotNull(first.capabilitySet.directMessage))
            val state = observe(DMConversationPresenter(accountType, contentKey))
            state.await {
                it.users
                    .takeSuccess()
                    ?.singleOrNull()
                    ?.name
                    ?.raw == "first"
            }

            detach()
            state.await { it.users is UiState.Error }

            val replacement = Source("replacement")
            attach(requireNotNull(replacement.capabilitySet.directMessage))
            state.await {
                it.users
                    .takeSuccess()
                    ?.singleOrNull()
                    ?.name
                    ?.raw == "replacement"
            }
            // Exercise the real ten-second polling effect, not just its rendered source.
            withTimeout(12_000) { replacement.polls.first { it > 0 } }
            assertEquals(0, first.polls.value)
        }

    private fun withFixture(block: suspend Fixture.() -> Unit) =
        runBlocking {
            val main = Executors.newSingleThreadExecutor { Thread(it, "plugin-page-reload") }.asCoroutineDispatcher()
            Dispatchers.setMain(main)
            val fixture = Fixture(CoroutineScope(main + SupervisorJob()))
            try {
                withContext(main) {
                    withTimeout(15_000) {
                        fixture.repository.addAccount(UiAccount(accountKey, PLATFORM), "credential")
                        fixture.block()
                    }
                }
            } finally {
                fixture.close()
                Dispatchers.resetMain()
                main.close()
            }
        }

    private inner class Fixture(
        val scope: CoroutineScope,
    ) {
        val root = createTestRootPath()
        val storage = OkioFileStorage(createTestFileSystem(), root)
        val app = Room.memoryDatabaseBuilder<AppDatabase>().setDriver(createDatabaseDriver()).build()
        val cache = Room.memoryDatabaseBuilder<CacheDatabase>().setDriver(createDatabaseDriver()).build()
        val appData = AppDataStore(storage)
        val registry = testPlatformRegistry()
        val drafts = DraftRepository(app, DraftMediaStore(storage))
        val repository =
            AccountRepository(
                app,
                scope,
                appData,
                cache,
                ProxyRepository(storage),
                registry,
                drafts,
            )

        init {
            startKoin {
                modules(
                    module {
                        testSingle { cache }
                        testSingle { appData }
                        testSingle { repository }
                        testSingle { drafts }
                        testSingle { RestoreDraftUseCase(drafts, repository) }
                        testSingle {
                            val store = DraftMediaStore(storage)
                            ComposeUseCase(
                                scope = scope,
                                inAppNotification =
                                    object : InAppNotification {
                                        override fun onProgress(
                                            message: Message,
                                            progress: Int,
                                            total: Int,
                                        ) = Unit

                                        override fun onSuccess(message: Message) = Unit

                                        override fun onError(
                                            message: Message,
                                            throwable: Throwable,
                                        ) = Unit
                                    },
                                appDataStore = appData,
                                saveDraftUseCase = SaveDraftUseCase(drafts, store),
                                sendDraftUseCase = SendDraftUseCase(drafts, repository, store),
                            )
                        }
                        testSingle<AccountService> { RepositoryAccountService(repository) }
                        testSingle<PreTranslationService> { NoopPreTranslationService }
                    },
                )
            }
        }

        fun attach(source: MicroblogDataSource) {
            registry.replaceExternal(
                PLATFORM,
                object : PlatformSpec by registry.defaultGuest {
                    override val platformId = PLATFORM
                    override val isDefaultGuest = false

                    override fun createDataSource(context: PlatformDataSourceContext) = source
                },
            )
        }

        fun detach() = registry.replaceExternal(PLATFORM, null)

        fun <T : Any> observe(presenter: PresenterBase<T>): MutableStateFlow<T?> {
            val state = MutableStateFlow<T?>(null)
            scope.launch { moleculeFlow(RecompositionMode.Immediate) { presenter.body() }.collect { state.value = it } }
            return state
        }

        suspend fun close() {
            scope.coroutineContext.job.cancelAndJoin()
            app.close()
            cache.close()
            stopKoin()
            deleteTestRootPath(root)
        }
    }

    private inner class Source(
        private val marker: String,
        private val badgeCount: Int = 1,
        private val canCompose: Boolean = false,
        private val composeVisibility: ComposeConfig.Visibility? = null,
        private val sourceAccountKey: MicroBlogKey = accountKey,
        val published: MutableList<String> = mutableListOf(),
        var failPublish: Boolean = false,
        private val threads: Boolean = false,
        var failThreadAt: Int = -1,
        var beforePublish: suspend () -> Unit = {},
    ) : MicroblogDataSource by UnavailableMicroblogDataSource,
        DataSourceCapabilityProvider {
        val polls = MutableStateFlow(0)
        val badgeFetches = MutableStateFlow(0)
        override val authenticatedAccountKey = sourceAccountKey
        override val authenticatedProfile = createSampleUser().copy(key = sourceAccountKey, nameInternal = marker.toUiPlainText())
        private val comments =
            object : RemoteLoader<UiTimelineV2> {
                override suspend fun load(
                    pageSize: Int,
                    request: PagingRequest,
                ): PagingResult<UiTimelineV2> =
                    PagingResult(
                        data =
                            listOf(
                                UiTimelineV2.Feed(
                                    title = marker,
                                    description = marker,
                                    url = "https://${accountKey.host}/$marker",
                                    createdAt = Instant.fromEpochMilliseconds(1).toUi(),
                                    source = UiTimelineV2.Feed.Source(marker, null),
                                    accountType = accountType,
                                ),
                            ),
                        endOfPaginationReached = true,
                    )
            }
        override val capabilitySet =
            DataSourceCapabilitySet(
                compose =
                    if (canCompose) {
                        object : ComposeDataSource, MicroblogDataSource by this {
                            override val accountKey = sourceAccountKey

                            override fun composeConfig(type: ComposeType) = ComposeConfig(visibility = composeVisibility, kagariThread = threads)

                            override suspend fun publish(
                                data: ComposeData,
                                progress: () -> Unit,
                            ) {
                                beforePublish()
                                if (failPublish) error("offline")
                                published += data.content
                            }

                            override suspend fun kagariPublishThreadItem(
                                data: ComposeData,
                                parent: KagariPostedRef?,
                                progress: () -> Unit,
                            ): KagariPostedRef {
                                if (published.size == failThreadAt) error("offline")
                                published += data.content
                                return KagariPostedRef("posted-${published.size}")
                            }
                        }
                    } else {
                        null
                    },
                notification =
                    NotificationCapability(
                        null,
                        object : NotificationDataSource {
                            override val notificationHandler =
                                NotificationHandler(
                                    accountKey,
                                    object : NotificationLoader {
                                        override suspend fun notificationBadgeCount(): Int {
                                            badgeFetches.value += 1
                                            return badgeCount
                                        }
                                    },
                                )
                        },
                    ),
                directMessage =
                    object : DirectMessageDataSource, MicroblogDataSource by this {
                        override val accountKey = this@PluginPageReloadTest.accountKey
                        override val directMessageHandler get() = error("Unused")

                        override fun directMessageConversation(
                            roomKey: MicroBlogKey,
                            scope: CoroutineScope,
                        ) = flowOf(PagingData.empty<UiDMItem>())

                        override fun getDirectMessageConversationInfo(roomKey: MicroBlogKey) =
                            Cacheable(
                                fetchSource = {},
                                cacheSource = { flowOf(UiDMRoom(roomKey, persistentListOf(authenticatedProfile), null, 0)) },
                            )

                        override suspend fun fetchNewDirectMessageForConversation(roomKey: MicroBlogKey) {
                            polls.value += 1
                        }

                        override suspend fun canSendDirectMessage(userKey: MicroBlogKey) = false
                    },
                article =
                    object : ArticleDataSource {
                        override suspend fun article(articleKey: MicroBlogKey) =
                            UiArticle(
                                key = articleKey.id,
                                title = marker,
                                content = uiArticleContentOf(emptyList()),
                            )

                        override fun articleComments(articleKey: MicroBlogKey) = comments
                    },
                gallery =
                    object : GalleryDataSource {
                        override fun galleryDetail(statusKey: MicroBlogKey) =
                            Cacheable(
                                fetchSource = {},
                                cacheSource = {
                                    flowOf(
                                        GalleryDetail(
                                            orientation = GalleryOrientation.Horizontal,
                                            statusKey = statusKey,
                                            accountType = accountType,
                                            url = "https://${accountKey.host}/$marker",
                                            images = persistentListOf(),
                                            title = marker,
                                            author = authenticatedProfile,
                                            createdAt = Instant.fromEpochMilliseconds(1).toUi(),
                                            content = null,
                                            isBookmarked = false,
                                            bookmarkAction = ClickEvent.Noop,
                                            matrix = persistentListOf(),
                                        ),
                                    )
                                },
                            )

                        override fun galleryComments(statusKey: MicroBlogKey) = comments

                        override fun galleryRecommendations(statusKey: MicroBlogKey) = comments

                        override suspend fun ugoiraMetadata(statusKey: MicroBlogKey): Nothing = error("unused")
                    },
                profile =
                    ProfileCapability(
                        this,
                        object : UserDataSource {
                            override val userHandler =
                                UserHandler(
                                    accountKey.host,
                                    object : UserLoader {
                                        override suspend fun userByHandleAndHost(uiHandle: UiHandle) = authenticatedProfile

                                        override suspend fun userById(id: String) = authenticatedProfile
                                    },
                                )
                        },
                    ),
            )

        override suspend fun profileTabs(userKey: MicroBlogKey) =
            persistentListOf(
                ProfileTab(name = UiText.Raw(marker), loader = comments, id = "posts"),
            )
    }

    private suspend fun <T : Any> MutableStateFlow<T?>.await(predicate: (T) -> Boolean): T =
        withTimeout(5_000) { filterNotNull().first(predicate) }

    private fun PagingState<UiTimelineV2>.firstTitle() = ((this as? PagingState.Success)?.peek(0) as? UiTimelineV2.Feed)?.title

    private companion object {
        const val PLATFORM = "PluginPageReload"
    }
}
