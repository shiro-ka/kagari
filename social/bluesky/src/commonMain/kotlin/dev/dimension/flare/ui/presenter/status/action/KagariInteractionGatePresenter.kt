package dev.dimension.flare.ui.presenter.status.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.bluesky.blueskyInteractionGateConfig
import dev.dimension.flare.data.datasource.bluesky.loadBlueskyInteractionGate
import dev.dimension.flare.data.datasource.bluesky.saveBlueskyInteractionGate
import dev.dimension.flare.data.datasource.microblog.InteractionGate
import dev.dimension.flare.data.datasource.microblog.InteractionGateList
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.ui.presenter.kagariSubmit
import dev.dimension.flare.ui.presenter.rememberKagariBluesky
import dev.dimension.flare.web.shared.WebIgnore
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@WebPresenter("kagariInteractionGate")
public class KagariInteractionGatePresenter(
    private val accountType: AccountType,
    private val statusKey: MicroBlogKey,
) : PresenterBase<KagariInteractionGateState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariInteractionGateState {
        val dataSource = accountService.rememberKagariBluesky(accountType)
        var current by remember { mutableStateOf<UiState<InteractionGate>>(UiState.Loading()) }
        var isReply by remember { mutableStateOf(false) }
        var lists by remember { mutableStateOf<List<InteractionGateList>?>(null) }
        var listsFailed by remember { mutableStateOf(false) }
        var listsAttempt by remember { mutableStateOf(0) }
        var saving by remember { mutableStateOf(false) }
        LaunchedEffect(dataSource) {
            val source = dataSource ?: return@LaunchedEffect
            current =
                kagariLoadState {
                    loadBlueskyInteractionGate(source.pdsService(), source.accountKey, statusKey.id)
                        .also { isReply = it.isReply }
                        .gate
                }
        }
        LaunchedEffect(dataSource, listsAttempt) {
            val source = dataSource ?: return@LaunchedEffect
            listsFailed = false
            runCatching { blueskyInteractionGateConfig(source.accountKey, source::pdsService).loadLists() }
                .onSuccess { lists = it }
                .onFailure { listsFailed = true }
        }
        return object : KagariInteractionGateState {
            override val current: UiState<InteractionGate> = current
            override val isReply: Boolean = isReply
            override val lists: List<InteractionGateList>? = lists
            override val listsFailed: Boolean = listsFailed

            override fun retryLists() {
                listsAttempt++
            }
            override val saving: Boolean = saving

            override fun save(
                gate: InteractionGate,
                onResult: (Boolean) -> Unit,
            ) {
                val source = dataSource ?: return onResult(false)
                scope.kagariSubmit(
                    busy = { saving = it },
                    onResult = { ok ->
                        onResult(ok)
                        if (ok) scope.launch { runCatching { source.postHandler.kagariReload(statusKey) } }
                    },
                ) {
                    saveBlueskyInteractionGate(source.pdsService(), source.accountKey, statusKey.id, gate)
                }
            }
        }
    }
}

@Immutable
public interface KagariInteractionGateState {
    public val current: UiState<InteractionGate>
    public val isReply: Boolean
    public val lists: List<InteractionGateList>?
    public val listsFailed: Boolean
    public val saving: Boolean

    public fun retryLists()

    @WebIgnore
    public fun save(
        gate: InteractionGate,
        onResult: (Boolean) -> Unit,
    )

    public fun saveGate(
        reply: InteractionGate.Reply,
        allowQuote: Boolean,
        onResult: (Boolean) -> Unit,
    ): Unit = save(InteractionGate(reply = reply, allowQuote = allowQuote), onResult)
}
