package dev.dimension.flare.ui.presenter.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@WebPresenter("kagariReloginMethod")
public class KagariReloginMethodPresenter(
    private val host: String,
    private val accountId: String,
) : PresenterBase<KagariReloginMethodPresenter.State>() {
    private val accountService: AccountService by koinInject()
    private val loginPlatformRegistry: LoginPlatformRegistry by koinInject()

    @Immutable
    public interface State {
        public val method: LoginMethodType?
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val methodFlow: Flow<LoginMethodType?> by lazy {
        val accountKey = MicroBlogKey(id = accountId, host = host)
        accountService
            .allAccountServicesFlow()
            .map { services -> services.firstOrNull { it.accountKey == accountKey }?.platformId }
            .distinctUntilChanged()
            .flatMapLatest { platformId ->
                platformId
                    ?.let(loginPlatformRegistry::get)
                    ?.reloginMethodFlow(accountKey)
                    ?: flowOf(null)
            }
    }

    @Composable
    override fun body(): State {
        val current by methodFlow.collectAsState(null)
        return object : State {
            override val method: LoginMethodType? = current
        }
    }
}
