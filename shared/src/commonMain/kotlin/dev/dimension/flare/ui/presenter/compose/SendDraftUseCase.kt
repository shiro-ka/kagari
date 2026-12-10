package dev.dimension.flare.ui.presenter.compose

import dev.dimension.flare.common.ComposeUploadProgress
import dev.dimension.flare.data.database.app.model.DraftContent
import dev.dimension.flare.data.database.app.model.DraftTargetStatus
import dev.dimension.flare.data.datasource.microblog.ComposeData
import dev.dimension.flare.data.datasource.microblog.ComposeMediaPhase
import dev.dimension.flare.data.datasource.microblog.ComposeMediaProgress
import dev.dimension.flare.data.datasource.microblog.KagariPostedRef
import dev.dimension.flare.data.datasource.microblog.kagariAllMedias
import dev.dimension.flare.data.datasource.microblog.kagariThreadItems
import dev.dimension.flare.data.datasource.microblog.kagariWithAllMedias
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.data.repository.ComposeDraftBundle
import dev.dimension.flare.data.repository.DraftMediaStore
import dev.dimension.flare.data.repository.DraftRepository
import dev.dimension.flare.data.repository.SaveDraftInput
import dev.dimension.flare.data.repository.SaveDraftTarget
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock

internal class SendDraftUseCase(
    private val draftRepository: DraftRepository,
    private val draftMediaStore: DraftMediaStore,
    private val findAccount: suspend (MicroBlogKey) -> UiAccount?,
    private val composeDraft: suspend (UiAccount, ComposeData, () -> Unit) -> Unit,
    private val composeThread: suspend (
        UiAccount,
        List<ComposeData>,
        Int,
        KagariPostedRef?,
        () -> Unit,
        suspend (Int, KagariPostedRef) -> Unit,
    ) -> Unit = { _, _, _, _, _, _ -> error("Threads are not supported.") },
) {
    constructor(
        draftRepository: DraftRepository,
        accountRepository: AccountRepository,
        draftMediaStore: DraftMediaStore,
    ) : this(
        draftRepository = draftRepository,
        draftMediaStore = draftMediaStore,
        findAccount = { accountRepository.find(it) },
        composeDraft = accountRepository::publish,
        composeThread = accountRepository::kagariPublishThread,
    )

    private val claimMutex = Mutex()

    suspend operator fun invoke(
        bundle: ComposeDraftBundle,
        onPrepared: suspend () -> Unit = {},
        onUpload: (ComposeUploadProgress) -> Unit = {},
        progress: suspend (ComposeProgressState) -> Unit,
    ) {
        withCancellationRecovery(bundle.groupId, bundle.accounts.map { it.accountKey }) { pendingTargets ->
            val savedGroupId =
                draftRepository.saveDraft(
                    input =
                        SaveDraftInput(
                            groupId = bundle.groupId,
                            content = bundle.template.toDraftContent(),
                            targets =
                                bundle.accounts.map {
                                    SaveDraftTarget(
                                        accountKey = it.accountKey,
                                        status = DraftTargetStatus.SENDING,
                                        attemptCount = 1,
                                        lastAttemptAt = Clock.System.now().toEpochMilliseconds(),
                                    )
                                },
                        ),
                ) { draftMediaStore.persist(bundle.groupId, bundle.template.kagariAllMedias()) }
            val saved = checkNotNull(draftRepository.draft(savedGroupId).firstOrNull())
            val data = bundle.template.kagariWithAllMedias(draftMediaStore.restore(saved.medias))
            onPrepared()
            sendDatas(
                targets =
                    bundle.accounts.map {
                        ComposeTargetData(
                            account = it,
                            data = data,
                            threadResume = saved.content.kagariThreadPosted[it.accountKey.toString()],
                        )
                    },
                groupId = savedGroupId,
                pendingTargets = pendingTargets,
                onUpload = onUpload,
                progress = progress,
            )
        }
    }

    suspend operator fun invoke(
        groupId: String,
        onUpload: (ComposeUploadProgress) -> Unit = {},
        progress: suspend (ComposeProgressState) -> Unit,
    ) {
        val datas =
            claimMutex.withLock {
                val draft = draftRepository.draft(groupId).firstOrNull() ?: return
                val targets =
                    draft.targets
                        .filter { it.status != DraftTargetStatus.SENDING }
                        .mapNotNull { target -> findAccount(target.accountKey)?.let { target to it } }
                if (targets.isEmpty()) return
                val medias = draftMediaStore.restore(draft.medias)
                val now = Clock.System.now().toEpochMilliseconds()
                withContext(NonCancellable) {
                    targets.forEach { (target, _) ->
                        draftRepository.updateTargetStatus(
                            groupId = groupId,
                            accountKey = target.accountKey,
                            status = DraftTargetStatus.SENDING,
                            attemptCount = 1,
                            lastAttemptAt = now,
                        )
                    }
                }
                targets.map { (target, account) ->
                    ComposeTargetData(
                        account = account,
                        data = draft.content.toComposeData(medias = medias),
                        threadResume = draft.content.kagariThreadPosted[target.accountKey.toString()],
                    )
                }
            }
        withCancellationRecovery(groupId, datas.map { it.account.accountKey }) { pendingTargets ->
            sendDatas(
                targets = datas,
                groupId = groupId,
                pendingTargets = pendingTargets,
                onUpload = onUpload,
                progress = progress,
            )
        }
    }

    private suspend fun withCancellationRecovery(
        groupId: String,
        accountKeys: List<MicroBlogKey>,
        send: suspend (MutableSet<MicroBlogKey>) -> Unit,
    ) {
        val pendingTargets = accountKeys.toMutableSet()
        var cancelled = false
        try {
            send(pendingTargets)
        } catch (cancellation: CancellationException) {
            cancelled = true
            throw cancellation
        } finally {
            if (cancelled || !currentCoroutineContext().isActive) {
                // Cover preparation, progress callbacks, and database writes as well as the upload.
                withContext(NonCancellable) {
                    pendingTargets.forEach { accountKey ->
                        draftRepository.updateTargetStatus(
                            groupId = groupId,
                            accountKey = accountKey,
                            status = DraftTargetStatus.FAILED,
                            errorMessage = "Upload cancelled",
                        )
                    }
                }
            }
        }
    }

    private suspend fun sendDatas(
        targets: List<ComposeTargetData>,
        groupId: String,
        pendingTargets: MutableSet<MicroBlogKey>,
        onUpload: (ComposeUploadProgress) -> Unit,
        progress: suspend (ComposeProgressState) -> Unit,
    ) {
        val progressTracker = ComposeProgressTracker(targets)
        progress(progressTracker.state())
        val failures = mutableListOf<Throwable>()
        targets.forEach { target ->
            draftRepository.updateTargetStatus(
                groupId = groupId,
                accountKey = target.account.accountKey,
                status = DraftTargetStatus.SENDING,
                attemptCount = 1,
                lastAttemptAt = Clock.System.now().toEpochMilliseconds(),
            )
            var pendingProgressTicks = 0
            val accountKey = target.account.accountKey
            var lastUpload: ComposeUploadProgress? = null
            val mediaProgress =
                ComposeMediaProgress { index, fraction, phase ->
                    val upload = progressTracker.upload(accountKey, index, fraction, phase)
                    val last = lastUpload
                    if (last == null ||
                        last.mediaIndex != upload.mediaIndex ||
                        last.processing != upload.processing ||
                        upload.fraction - last.fraction >= UPLOAD_REPORT_STEP ||
                        fraction >= 1f
                    ) {
                        lastUpload = upload
                        onUpload(upload)
                    }
                }
            try {
                withContext(mediaProgress) {
                    if (target.data.kagariThread.isEmpty()) {
                        composeDraft(target.account, target.data) {
                            pendingProgressTicks++
                        }
                    } else {
                        composeThread(
                            target.account,
                            target.data.kagariThreadItems(),
                            target.threadResume?.next ?: 0,
                            target.threadResume?.posted,
                            { pendingProgressTicks++ },
                        ) { index, ref ->
                            withContext(NonCancellable) {
                                draftRepository.kagariUpdateThreadPosted(groupId, accountKey, index + 1, ref)
                            }
                        }
                    }
                    // Publishing succeeded: retire this target before progress reporting can be cancelled.
                    withContext(NonCancellable) {
                        draftRepository.deleteTarget(groupId, target.account.accountKey)
                        pendingTargets.remove(target.account.accountKey)
                    }
                }
                repeat(pendingProgressTicks) {
                    progressTracker.onComposeProgress(target.account.accountKey)
                    progress(progressTracker.state())
                }
                progressTracker.onComposeSuccess(target.account.accountKey)
                progress(progressTracker.state())
            } catch (throwable: Exception) {
                if (!currentCoroutineContext().isActive) {
                    throw throwable
                }
                repeat(pendingProgressTicks) {
                    progressTracker.onComposeProgress(target.account.accountKey)
                    progress(progressTracker.state())
                }
                draftRepository.updateTargetStatus(
                    groupId = groupId,
                    accountKey = target.account.accountKey,
                    status = DraftTargetStatus.FAILED,
                    errorMessage = throwable.message,
                    attemptCount = 1,
                    lastAttemptAt = Clock.System.now().toEpochMilliseconds(),
                )
                pendingTargets.remove(target.account.accountKey)
                failures += throwable
            }
        }
        if (failures.isEmpty()) {
            progress(ComposeProgressState.Success)
        } else {
            progress(ComposeProgressState.Error(ComposeDraftFailedException(failures)))
        }
    }
}

private class ComposeProgressTracker(
    targets: List<ComposeTargetData>,
) {
    private val mediaStepLimitsByAccount =
        targets.associate { it.account.accountKey to it.data.kagariAllMedias().size }
    private val completedMediaStepsByAccount = mutableMapOf<MicroBlogKey, Int>()
    private val completedSendAccounts = mutableSetOf<MicroBlogKey>()
    private val maxSteps = targets.sumOf { it.data.kagariAllMedias().size + 1 }
    private val uploadWeight = targets.sumOf { it.data.kagariAllMedias().size + PUBLISH_UPLOAD_WEIGHT }
    private var completedSteps = 0

    fun onComposeProgress(accountKey: MicroBlogKey) {
        val mediaLimit = mediaStepLimitsByAccount.getValue(accountKey)
        val currentMediaSteps = completedMediaStepsByAccount[accountKey] ?: 0
        if (currentMediaSteps >= mediaLimit) {
            return
        }
        completedMediaStepsByAccount[accountKey] = currentMediaSteps + 1
        completedSteps++
    }

    fun onComposeSuccess(accountKey: MicroBlogKey) {
        if (completedSendAccounts.add(accountKey)) {
            completedSteps++
        }
    }

    fun upload(
        accountKey: MicroBlogKey,
        index: Int,
        fraction: Float,
        phase: ComposeMediaPhase,
    ): ComposeUploadProgress {
        val mediaCount = mediaStepLimitsByAccount.getValue(accountKey)
        val done = completedMediaStepsByAccount.values.sum() + completedSendAccounts.size * PUBLISH_UPLOAD_WEIGHT
        val overall =
            if (uploadWeight <= 0.0) {
                0f
            } else {
                ((done + index.coerceIn(0, mediaCount) + fraction) / uploadWeight).toFloat().coerceIn(0f, 1f)
            }
        return ComposeUploadProgress(
            fraction = overall,
            mediaIndex = index,
            mediaCount = mediaCount,
            video = phase != ComposeMediaPhase.Uploading,
            processing = phase == ComposeMediaPhase.ProcessingVideo,
        )
    }

    fun state(): ComposeProgressState.Progress =
        ComposeProgressState.Progress(
            current = completedSteps,
            max = maxSteps,
        )
}

private const val UPLOAD_REPORT_STEP = 0.01f
private const val PUBLISH_UPLOAD_WEIGHT = 0.1

private data class ComposeTargetData(
    val account: UiAccount,
    val data: ComposeData,
    val threadResume: DraftContent.DraftKagariThreadPosted? = null,
)

internal class ComposeDraftFailedException(
    val failures: List<Throwable>,
) : Exception(
        failures.firstOrNull()?.message ?: "Compose failed.",
    )
