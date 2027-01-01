package dev.dimension.flare.ui.presenter.home.bluesky

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.model.UiList
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariFeed")
public class KagariWebFeedPresenter(
    private val accountType: AccountType,
    private val uri: String,
) : PresenterBase<KagariWebFeedState>() {
    @Composable
    override fun body(): KagariWebFeedState {
        var attempt by remember { mutableIntStateOf(0) }
        val feed = remember(accountType, uri, attempt) { BlueskyFeedPresenter(accountType, uri) }
        val state = feed.body()
        return object : KagariWebFeedState {
            override val info: UiState<UiList.Feed> = state.info
            override val timeline: PagingState<UiTimelineV2> = state.timeline
            override val subscribed: UiState<Boolean> = state.subscribed

            override fun subscribe() {
                state.info.takeSuccess()?.let(state::subscribe)
            }

            override fun unsubscribe() {
                state.info.takeSuccess()?.let(state::unsubscribe)
            }

            override fun favorite() {
                state.info.takeSuccess()?.let(state::favorite)
            }

            override fun unfavorite() {
                state.info.takeSuccess()?.let(state::unfavorite)
            }

            override fun retry() {
                attempt++
            }
        }
    }
}

@Immutable
public interface KagariWebFeedState {
    public val info: UiState<UiList.Feed>
    public val timeline: PagingState<UiTimelineV2>
    public val subscribed: UiState<Boolean>

    public fun subscribe()

    public fun unsubscribe()

    public fun favorite()

    public fun unfavorite()

    public fun retry()
}
