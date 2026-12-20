package dev.dimension.flare.ui.presenter.dm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.model.UiDMRoom
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariDmRequests")
public class KagariWebDMRequestsPresenter(
    private val accountType: AccountType,
) : PresenterBase<KagariWebDMRequestsState>() {
    @Composable
    override fun body(): KagariWebDMRequestsState {
        val rooms = remember(accountType) { KagariDMRequestsPresenter(accountType) }.body()
        return object : KagariWebDMRequestsState {
            override val rooms: PagingState<UiDMRoom> = rooms
        }
    }
}

@Immutable
public interface KagariWebDMRequestsState {
    public val rooms: PagingState<UiDMRoom>
}
