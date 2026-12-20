package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariFollowList")
public class KagariFollowListPresenter(
    private val accountType: AccountType,
    private val userKey: MicroBlogKey,
    private val fans: Boolean,
) : PresenterBase<KagariFollowListPresenter.State>() {
    @Immutable
    public interface State {
        public val listState: PagingState<UiProfile>
    }

    @Composable
    override fun body(): State {
        val presenter =
            remember(accountType, userKey, fans) {
                if (fans) {
                    FansPresenter(accountType, userKey)
                } else {
                    FollowingPresenter(accountType, userKey)
                }
            }
        val state = presenter.body()
        return object : State {
            override val listState = state.listState
        }
    }
}
