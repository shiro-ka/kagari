package dev.dimension.flare.ui.presenter.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.ui.presenter.PresenterBase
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

    public fun delete(groupId: String)
}

@WebPresenter("kagariWebDraftBox")
public class KagariWebDraftBoxPresenter : PresenterBase<KagariWebDraftBoxState>() {
    @Composable
    override fun body(): KagariWebDraftBoxState {
        val state = remember { DraftBoxPresenter() }.body()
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

            override fun delete(groupId: String) {
                state.delete(groupId)
            }
        }
    }
}
