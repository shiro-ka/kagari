package dev.dimension.flare.ui.presenter.dm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.paging.compose.collectAsLazyPagingItems
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.toPagingState
import dev.dimension.flare.data.datasource.microblog.capabilities
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.data.repository.accountServiceProvider
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiDMRoom
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLaunch
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope

@WebPresenter(name = "kagariSendViaChat")
public class KagariSendViaChatPresenter(
    private val accountKey: MicroBlogKey,
    private val uri: String,
    private val cid: String,
) : PresenterBase<KagariSendViaChatState>() {
    private val accountRepository: AccountRepository by koinInject()
    private val appScope: CoroutineScope by koinInject()

    @Composable
    override fun body(): KagariSendViaChatState {
        val scope = rememberCoroutineScope()
        val serviceState =
            accountServiceProvider(accountType = AccountType.Specific(accountKey), repository = accountRepository)
        val directMessageState =
            remember(serviceState) {
                serviceState.map { requireNotNull(it.capabilities.directMessage) }
            }
        val directMessage = (directMessageState as? UiState.Success)?.data
        var sending by remember { mutableStateOf(false) }
        val rooms =
            directMessageState
                .map { source ->
                    remember(source) {
                        source.directMessageList(scope = scope)
                    }.collectAsLazyPagingItems()
                }.toPagingState()
        return object : KagariSendViaChatState {
            override val rooms: PagingState<UiDMRoom> = rooms
            override val sending: Boolean = sending

            override fun send(
                roomKey: MicroBlogKey,
                text: String,
                onResult: (Boolean) -> Unit,
            ) {
                val handler = directMessage?.directMessageHandler ?: return onResult(false)
                appScope.kagariLaunch(
                    busy = { sending = it },
                    onDone = { onResult(it.getOrDefault(false)) },
                ) { handler.kagariSendPost(roomKey, text, uri, cid) }
            }
        }
    }
}

@Immutable
public interface KagariSendViaChatState {
    public val rooms: PagingState<UiDMRoom>
    public val sending: Boolean

    public fun send(
        roomKey: MicroBlogKey,
        text: String,
        onResult: (Boolean) -> Unit,
    )
}
