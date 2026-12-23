package dev.dimension.flare.ui.presenter.status.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostVersion
import dev.dimension.flare.data.datasource.microblog.datasource.KagariPostVersionsDataSource
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.data.repository.accountServiceFlow
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.collectAsUiState
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter(name = "kagariPostVersions")
public class KagariPostVersionsPresenter(
    private val accountType: AccountType,
    private val statusKey: MicroBlogKey,
) : PresenterBase<KagariPostVersionsState>() {
    private val accountRepository: AccountRepository by koinInject()

    @Composable
    override fun body(): KagariPostVersionsState {
        val flow = remember(accountType) { accountServiceFlow(accountType, accountRepository) }
        val service by flow.collectAsUiState()
        val dataSource = service.takeSuccess() as? KagariPostVersionsDataSource
        var versions by remember { mutableStateOf<UiState<List<KagariPostVersion>>>(UiState.Loading()) }
        var reloadKey by remember { mutableIntStateOf(0) }
        LaunchedEffect(dataSource, reloadKey) {
            val source = dataSource ?: return@LaunchedEffect
            versions = UiState.Loading()
            versions =
                runCatching { source.kagariPostVersions(statusKey) }
                    .fold(
                        onSuccess = { UiState.Success(it) },
                        onFailure = { UiState.Error(it) },
                    )
        }

        return object : KagariPostVersionsState {
            override val versions: UiState<List<KagariPostVersion>> = versions

            override fun retry() {
                reloadKey++
            }
        }
    }
}

@Immutable
public interface KagariPostVersionsState {
    public val versions: UiState<List<KagariPostVersion>>

    public fun retry()
}
