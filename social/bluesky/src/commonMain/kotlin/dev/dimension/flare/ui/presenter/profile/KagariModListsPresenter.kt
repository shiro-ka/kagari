package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.bluesky.KagariModListSummary
import dev.dimension.flare.data.datasource.bluesky.kagariCreateModList
import dev.dimension.flare.data.datasource.bluesky.kagariLoadSubscribedModLists
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.ui.presenter.kagariSubmit
import dev.dimension.flare.ui.presenter.rememberKagariBluesky
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope

@WebPresenter("kagariModLists")
public class KagariModListsPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariModListsState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariModListsState {
        val bluesky = accountService.rememberKagariBluesky(AccountType.Specific(accountKey))
        var lists by remember { mutableStateOf<UiState<List<KagariModListSummary>>>(UiState.Loading()) }
        var generation by remember { mutableIntStateOf(0) }
        var saving by remember { mutableStateOf(false) }
        LaunchedEffect(bluesky, generation) {
            val source = bluesky ?: return@LaunchedEffect
            lists = kagariLoadState { source.kagariService().kagariLoadSubscribedModLists(accountKey) }
        }
        return object : KagariModListsState {
            override val lists: UiState<List<KagariModListSummary>> = lists
            override val saving: Boolean = saving

            override fun refresh() {
                generation++
            }

            override fun create(
                name: String,
                description: String?,
                onResult: (String?) -> Unit,
            ) {
                val source = bluesky ?: return onResult(null)
                var created: String? = null
                scope.kagariSubmit(
                    busy = { saving = it },
                    onResult = { ok ->
                        if (ok) generation++
                        onResult(created.takeIf { ok })
                    },
                ) {
                    created = source.kagariService().kagariCreateModList(accountKey, name, description)
                }
            }
        }
    }
}

@Immutable
public interface KagariModListsState {
    public val lists: UiState<List<KagariModListSummary>>
    public val saving: Boolean

    public fun refresh()

    public fun create(
        name: String,
        description: String?,
        onResult: (String?) -> Unit,
    )
}
