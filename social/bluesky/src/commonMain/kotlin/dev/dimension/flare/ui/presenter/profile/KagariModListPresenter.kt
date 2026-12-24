package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.bluesky.BlueskyDataSource
import dev.dimension.flare.data.datasource.bluesky.KagariModListDetail
import dev.dimension.flare.data.datasource.bluesky.kagariDeleteModList
import dev.dimension.flare.data.datasource.bluesky.kagariLoadModList
import dev.dimension.flare.data.datasource.bluesky.kagariSetModListBlocked
import dev.dimension.flare.data.datasource.bluesky.kagariSetModListMuted
import dev.dimension.flare.data.datasource.bluesky.kagariUpdateModList
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.ui.presenter.kagariSubmit
import dev.dimension.flare.ui.presenter.rememberKagariBluesky
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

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
        var generation by remember { mutableIntStateOf(0) }
        LaunchedEffect(bluesky, uri, generation) {
            val source = bluesky ?: return@LaunchedEffect
            val loaded = kagariLoadState { source.pdsService().kagariLoadModList(accountKey, uri) }
            loaded.takeSuccess()?.let { list ->
                if (list.mine) {
                    runCatching { source.listMemberHandler.kagariReplaceMembers(uri, list.members) }
                }
            }
            detail = loaded
        }

        fun forgetMembers(
            source: BlueskyDataSource,
            deleteUserHistory: Boolean,
        ) {
            val members =
                detail
                    .takeSuccess()
                    ?.members
                    .orEmpty()
                    .map { it.key }
                    .filter { it != accountKey }
            if (members.isEmpty()) return
            scope.launch {
                runCatching { source.relationHandler.kagariForgetUsers(members, deleteUserHistory) }
            }
        }
        return object : KagariModListState {
            override val detail: UiState<KagariModListDetail> = detail
            override val saving: Boolean = saving

            override fun refresh() {
                generation++
            }

            override fun update(
                name: String,
                description: String?,
                onResult: (Boolean) -> Unit,
            ) {
                val source = bluesky ?: return onResult(false)
                scope.kagariSubmit(
                    busy = { saving = it },
                    onResult = { ok ->
                        if (ok) detail = detail.map { it.copy(name = name, description = description) }
                        onResult(ok)
                    },
                ) {
                    source.pdsService().kagariUpdateModList(accountKey, uri, name, description)
                }
            }

            override fun delete(onResult: (Boolean) -> Unit) {
                val source = bluesky ?: return onResult(false)
                scope.kagariSubmit(busy = { saving = it }, onResult = onResult) {
                    source.pdsService().kagariDeleteModList(accountKey, uri)
                }
            }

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
                        if (ok && muted) forgetMembers(source, deleteUserHistory = false)
                    },
                ) {
                    source.pdsService().kagariSetModListMuted(uri, muted)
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
                        if (ok && blocked) forgetMembers(source, deleteUserHistory = true)
                    },
                ) {
                    source.pdsService().kagariSetModListBlocked(accountKey, uri, blocked)
                }
            }
        }
    }
}

@Immutable
public interface KagariModListState {
    public val detail: UiState<KagariModListDetail>
    public val saving: Boolean

    public fun refresh()

    public fun update(
        name: String,
        description: String?,
        onResult: (Boolean) -> Unit,
    )

    public fun delete(onResult: (Boolean) -> Unit)

    public fun setMuted(
        muted: Boolean,
        onResult: (Boolean) -> Unit,
    )

    public fun setBlocked(
        blocked: Boolean,
        onResult: (Boolean) -> Unit,
    )
}
