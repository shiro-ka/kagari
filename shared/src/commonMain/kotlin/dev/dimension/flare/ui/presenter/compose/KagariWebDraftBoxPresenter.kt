package dev.dimension.flare.ui.presenter.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import dev.dimension.flare.data.repository.DraftRepository
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.settings.AccountsPresenter
import kotlinx.coroutines.flow.map
import dev.dimension.flare.web.shared.WebPresenter

public enum class KagariWebDraftStatus {
    Sending,
    Failed,
    Draft,
}

@Immutable
public data class KagariWebDraft(
    val groupId: String,
    val status: KagariWebDraftStatus,
    val updatedAtMillis: Long,
    val content: String,
    val spoilerText: String?,
    val avatarUrls: List<String>,
    val accountHandles: List<String>,
    val mediaCount: Int,
)

@Immutable
public interface KagariWebDraftBoxState {
    public val items: List<KagariWebDraft>
    public val loaded: Boolean

    public fun delete(groupId: String)
}

@WebPresenter("kagariWebDraftBox")
public class KagariWebDraftBoxPresenter : PresenterBase<KagariWebDraftBoxState>() {
    private val draftRepository: DraftRepository by koinInject()

    @Composable
    override fun body(): KagariWebDraftBoxState {
        val state = remember { DraftBoxPresenter() }.body()
        val draftsLoaded by remember { draftRepository.visibleDrafts.map { true } }.collectAsState(false)
        val accountsLoaded = remember { AccountsPresenter() }.body().accounts !is UiState.Loading
        val items =
            remember(state.items) {
                state.items.map { draft ->
                    KagariWebDraft(
                        groupId = draft.groupId,
                        status = KagariWebDraftStatus.entries[draft.status.ordinal],
                        updatedAtMillis = draft.updatedAt.value.toEpochMilliseconds(),
                        content = draft.data.content,
                        spoilerText = draft.data.spoilerText,
                        avatarUrls = draft.accounts.mapNotNull { it.avatar?.url },
                        accountHandles = draft.accounts.map { it.account.accountKey.toString() },
                        mediaCount = draft.medias.size,
                    )
                }
            }
        return object : KagariWebDraftBoxState {
            override val items: List<KagariWebDraft> = items
            override val loaded: Boolean = draftsLoaded && accountsLoaded

            override fun delete(groupId: String) {
                state.delete(groupId)
            }
        }
    }
}
