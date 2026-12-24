package dev.dimension.flare.ui.presenter.status.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.microblog.capabilities
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditDataSource
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditDetail
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostEditFailure
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.data.repository.accountServiceFlow
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.collectAsUiState
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

@WebPresenter(name = "kagariPostEdit")
public class KagariPostEditPresenter(
    private val accountType: AccountType,
    private val statusKey: MicroBlogKey,
) : PresenterBase<KagariPostEditState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountRepository: AccountRepository by koinInject()

    @Composable
    override fun body(): KagariPostEditState {
        val flow = remember(accountType) { accountServiceFlow(accountType, accountRepository) }
        val service by flow.collectAsUiState()
        val source = service.takeSuccess()
        val dataSource = source as? KagariPostEditDataSource
        var detail by remember { mutableStateOf<UiState<KagariPostEditDetail>>(UiState.Loading()) }
        var saving by remember { mutableStateOf(false) }
        var failure by remember { mutableStateOf<KagariPostEditFailure?>(null) }
        var reloadKey by remember { mutableIntStateOf(0) }
        LaunchedEffect(service, reloadKey) {
            val current = service
            if (current is UiState.Error) {
                detail = UiState.Error(current.throwable)
                return@LaunchedEffect
            }
            if (current !is UiState.Success) return@LaunchedEffect
            val editSource = current.data as? KagariPostEditDataSource
            if (editSource == null) {
                detail = UiState.Error(UnsupportedOperationException())
                return@LaunchedEffect
            }
            detail = UiState.Loading()
            detail = kagariLoadState { editSource.kagariPostEditDetail(statusKey) }
            val loaded = detail.takeSuccess()
            if (loaded != null && Clock.System.now().toEpochMilliseconds() >= loaded.deadlineEpochMillis) {
                failure = KagariPostEditFailure.Expired
            }
        }

        return object : KagariPostEditState {
            override val detail: UiState<KagariPostEditDetail> = detail
            override val saving: Boolean = saving
            override val failure: KagariPostEditFailure? = failure

            override fun retry() {
                reloadKey++
            }

            override fun clearFailure() {
                failure = null
            }

            override fun save(
                text: String,
                alts: List<String>,
                onResult: (Boolean) -> Unit,
            ) {
                val editSource = dataSource ?: return onResult(false)
                saving = true
                failure = null
                scope.launch {
                    val result =
                        runCatching { editSource.kagariSavePostEdit(statusKey, text, alts) }
                            .getOrElse { KagariPostEditFailure.Failed }
                    if (result == null || result == KagariPostEditFailure.Unconfirmed || result == KagariPostEditFailure.RevertFailed) {
                        runCatching { source.capabilities.post?.postHandler?.kagariReload(statusKey) }
                    }
                    withContext(Dispatchers.Main) {
                        saving = false
                        failure = result
                        onResult(result == null)
                    }
                }
            }
        }
    }
}

@Immutable
public interface KagariPostEditState {
    public val detail: UiState<KagariPostEditDetail>
    public val saving: Boolean
    public val failure: KagariPostEditFailure?

    public fun retry()

    public fun clearFailure()

    public fun save(
        text: String,
        alts: List<String>,
        onResult: (Boolean) -> Unit,
    )
}
