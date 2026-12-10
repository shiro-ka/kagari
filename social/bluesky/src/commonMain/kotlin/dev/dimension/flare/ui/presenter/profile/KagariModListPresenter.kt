package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.bluesky.KagariModListDetail
import dev.dimension.flare.data.datasource.bluesky.kagariLoadModList
import dev.dimension.flare.data.datasource.bluesky.kagariSetModListBlocked
import dev.dimension.flare.data.datasource.bluesky.kagariSetModListMuted
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.ui.presenter.kagariSubmit
import dev.dimension.flare.ui.presenter.rememberKagariBluesky
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope

@WebPresenter("kagariModList")
public class KagariModListPresenter(
    private val accountKey: MicroBlogKey,
    private val uri: String,
) : PresenterBase<KagariModListState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariModListState {
        val bluesky = accountService.rememberKagariBluesky(AccountType.Specific(accountKey))
        var detail by remember { mutableStateOf<UiState<KagariModListDetail>>(UiState.Loading()) }
        var saving by remember { mutableStateOf(false) }
        LaunchedEffect(bluesky, uri) {
            val source = bluesky ?: return@LaunchedEffect
            detail = kagariLoadState { source.kagariService().kagariLoadModList(accountKey, uri) }
        }
        return object : KagariModListState {
            override val detail: UiState<KagariModListDetail> = detail
            override val saving: Boolean = saving

            override fun setMuted(
                muted: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                val source = bluesky ?: return onResult(false)
                scope.kagariSubmit(
                    busy = { saving = it },
                    onResult = { ok ->
                        if (ok) detail = detail.map { it.copy(muted = muted) }
                        onResult(ok)
                    },
                ) {
                    source.kagariService().kagariSetModListMuted(uri, muted)
                }
            }

            override fun setBlocked(
                blocked: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                val source = bluesky ?: return onResult(false)
                scope.kagariSubmit(
                    busy = { saving = it },
                    onResult = { ok ->
                        if (ok) detail = detail.map { it.copy(blocked = blocked) }
                        onResult(ok)
                    },
                ) {
                    source.kagariService().kagariSetModListBlocked(accountKey, uri, blocked)
                }
            }
        }
    }
}

@Immutable
public interface KagariModListState {
    public val detail: UiState<KagariModListDetail>
    public val saving: Boolean

    public fun setMuted(
        muted: Boolean,
        onResult: (Boolean) -> Unit,
    )

    public fun setBlocked(
        blocked: Boolean,
        onResult: (Boolean) -> Unit,
    )
}
