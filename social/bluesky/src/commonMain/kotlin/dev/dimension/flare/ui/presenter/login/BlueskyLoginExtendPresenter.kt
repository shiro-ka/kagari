package dev.dimension.flare.ui.presenter.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import dev.dimension.flare.data.platform.BLUESKY_PLATFORM_ID
import dev.dimension.flare.data.platform.BlueskyCredential
import dev.dimension.flare.data.platform.oAuthDaysLeftToExtend
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.presenter.KagariCachedProfilePresenter
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariAccountLabel
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@WebPresenter("blueskyLoginExtend")
public class BlueskyLoginExtendPresenter : PresenterBase<BlueskyLoginExtendState>() {
    private val accountService: AccountService by koinInject()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val credentialsFlow: Flow<List<Pair<MicroBlogKey, BlueskyCredential?>>> by lazy {
        accountService
            .allAccountServicesFlow()
            .map { services ->
                services
                    .filter { it.platformId == BLUESKY_PLATFORM_ID }
                    .map { it.accountKey }
                    .distinct()
            }.distinctUntilChanged()
            .flatMapLatest { keys ->
                if (keys.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(
                        keys.map { accountKey ->
                            accountService
                                .credentialFlow(accountKey, BlueskyCredential.serializer())
                                .map<BlueskyCredential, BlueskyCredential?> { it }
                                .catch { emit(null) }
                                .map { accountKey to it }
                        },
                    ) { it.toList() }
                }
            }
    }

    @Composable
    override fun body(): BlueskyLoginExtendState {
        val credentials by credentialsFlow.collectAsState(emptyList())
        val nowMillis by produceState(Clock.System.now().toEpochMilliseconds()) {
            while (true) {
                delay(1.hours)
                value = Clock.System.now().toEpochMilliseconds()
            }
        }
        val expiring =
            credentials.mapNotNull { (accountKey, credential) ->
                credential?.oAuthDaysLeftToExtend(nowMillis)?.let { accountKey to it }
            }
        val accounts =
            expiring.map { (accountKey, daysLeft) ->
                key(accountKey) {
                    val cached = remember(accountKey) { KagariCachedProfilePresenter(accountKey) }.body()
                    BlueskyLoginExtendAccount(
                        accountKey = accountKey,
                        platformId = BLUESKY_PLATFORM_ID,
                        label = cached.kagariAccountLabel(accountKey),
                        daysLeft = daysLeft,
                    )
                }
            }
        return object : BlueskyLoginExtendState {
            override val accounts: List<BlueskyLoginExtendAccount> = accounts
        }
    }
}

@Immutable
public data class BlueskyLoginExtendAccount(
    val accountKey: MicroBlogKey,
    val platformId: String,
    val label: String,
    val daysLeft: Int,
)

@Immutable
public interface BlueskyLoginExtendState {
    public val accounts: List<BlueskyLoginExtendAccount>
}
