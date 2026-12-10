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
import dev.dimension.flare.data.datasource.bluesky.kagariLoadSubscribedModLists
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.ui.presenter.rememberKagariBluesky
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariModLists")
public class KagariModListsPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariModListsState>() {
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariModListsState {
        val bluesky = accountService.rememberKagariBluesky(AccountType.Specific(accountKey))
        var lists by remember { mutableStateOf<UiState<List<KagariModListSummary>>>(UiState.Loading()) }
        var generation by remember { mutableIntStateOf(0) }
        LaunchedEffect(bluesky, generation) {
            val source = bluesky ?: return@LaunchedEffect
            lists = kagariLoadState { source.kagariService().kagariLoadSubscribedModLists() }
        }
        return object : KagariModListsState {
            override val lists: UiState<List<KagariModListSummary>> = lists

            override fun refresh() {
                generation++
            }
        }
    }
}

@Immutable
public interface KagariModListsState {
    public val lists: UiState<List<KagariModListSummary>>

    public fun refresh()
}
