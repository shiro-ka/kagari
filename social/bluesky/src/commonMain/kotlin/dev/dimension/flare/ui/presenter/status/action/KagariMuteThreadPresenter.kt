package dev.dimension.flare.ui.presenter.status.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import dev.dimension.flare.data.datasource.microblog.KagariCachedMenus
import dev.dimension.flare.data.datasource.microblog.KagariPostModerationSource
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariSubmit
import dev.dimension.flare.ui.presenter.rememberKagariService
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@WebPresenter("kagariMuteThread")
public class KagariMuteThreadPresenter(
    private val accountType: AccountType,
    private val statusKey: MicroBlogKey,
    private val rootUri: String,
) : PresenterBase<KagariMuteThreadState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariMuteThreadState {
        val service = accountService.rememberKagariService(accountType)
        val moderation = service as? KagariPostModerationSource
        return object : KagariMuteThreadState {
            override val ready: Boolean = moderation != null

            override fun setMuted(
                mute: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                if (moderation == null) return onResult(false)
                scope.kagariSubmit(
                    onResult = { ok ->
                        onResult(ok)
                        if (ok) scope.launch { runCatching { KagariCachedMenus(accountType).setThreadMuted(statusKey, rootUri, mute) } }
                    },
                ) {
                    moderation.kagariSetThreadMuted(rootUri, mute)
                }
            }
        }
    }
}

@Immutable
public interface KagariMuteThreadState {
    public val ready: Boolean

    public fun setMuted(
        mute: Boolean,
        onResult: (Boolean) -> Unit,
    )
}
