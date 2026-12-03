package dev.dimension.flare.ui.presenter.home.bluesky

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.mapItems
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.model.UiList
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariFeeds")
public class KagariWebFeedsPresenter(
    private val accountType: AccountType,
) : PresenterBase<KagariWebFeedsState>() {
    @Composable
    override fun body(): KagariWebFeedsState {
        val feeds = remember(accountType) { BlueskyFeedsPresenter(accountType) }
        val state = feeds.body()
        val popular = remember(state.popularFeeds) { state.popularFeeds.mapItems { KagariFeedCandidate(it.first, it.second) } }
        return object : KagariWebFeedsState {
            override val myFeeds: PagingState<UiList.Feed> = state.myFeeds
            override val popularFeeds: PagingState<KagariFeedCandidate> = popular

            override fun search(value: String) {
                state.search(value)
            }

            override fun subscribe(feedId: String) {
                findFeed(feedId)?.let(state::subscribe)
            }

            override fun unsubscribe(feedId: String) {
                findFeed(feedId)?.let(state::unsubscribe)
            }

            private fun findFeed(feedId: String): UiList.Feed? =
                state.myFeeds.findItem { it.id == feedId }
                    ?: state.popularFeeds.findItem { it.first.id == feedId }?.first
        }
    }
}

private fun <T : Any> PagingState<T>.findItem(predicate: (T) -> Boolean): T? {
    if (this !is PagingState.Success) return null
    for (index in 0 until itemCount) {
        val item = peek(index) ?: continue
        if (predicate(item)) return item
    }
    return null
}

@Immutable
public data class KagariFeedCandidate(
    val feed: UiList.Feed,
    val subscribed: Boolean,
)

@Immutable
public interface KagariWebFeedsState {
    public val myFeeds: PagingState<UiList.Feed>
    public val popularFeeds: PagingState<KagariFeedCandidate>

    public fun search(value: String)

    public fun subscribe(feedId: String)

    public fun unsubscribe(feedId: String)
}
