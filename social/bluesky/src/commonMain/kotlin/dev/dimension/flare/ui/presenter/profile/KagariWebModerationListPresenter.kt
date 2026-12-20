package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.data.datasource.bluesky.kagariBlockedAccounts
import dev.dimension.flare.data.datasource.bluesky.kagariMutedAccounts
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariModerationList")
public class KagariWebModerationListPresenter(
    private val accountType: AccountType,
    private val blocked: Boolean,
) : PresenterBase<KagariWebModerationListPresenter.State>() {
    @Immutable
    public interface State {
        public val listState: PagingState<UiProfile>
    }

    @Composable
    override fun body(): State {
        val presenter =
            remember(accountType, blocked) {
                KagariUserListPresenter(accountType) { service ->
                    if (blocked) service.kagariBlockedAccounts() else service.kagariMutedAccounts()
                }
            }
        val state = presenter.body()
        return object : State {
            override val listState = state.listState
        }
    }
}
