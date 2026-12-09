package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.bluesky.KagariContentFilters
import dev.dimension.flare.data.datasource.bluesky.KagariContentLabel
import dev.dimension.flare.data.datasource.bluesky.KagariLabelVisibility
import dev.dimension.flare.data.datasource.bluesky.kagariLoadContentFilters
import dev.dimension.flare.data.datasource.bluesky.kagariUpdateContentFilters
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.kagariLoadState
import dev.dimension.flare.ui.presenter.kagariSubmit
import dev.dimension.flare.ui.presenter.rememberKagariBluesky
import kotlinx.coroutines.CoroutineScope

public class KagariContentFiltersPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariContentFiltersState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariContentFiltersState {
        val bluesky = accountService.rememberKagariBluesky(AccountType.Specific(accountKey))
        var filters by remember { mutableStateOf<UiState<KagariContentFilters>>(UiState.Loading()) }
        var saving by remember { mutableStateOf(false) }
        LaunchedEffect(bluesky) {
            val source = bluesky ?: return@LaunchedEffect
            filters = kagariLoadState { source.kagariService().kagariLoadContentFilters(accountKey) }
        }

        fun update(
            adultContentEnabled: Boolean?,
            label: Pair<KagariContentLabel, KagariLabelVisibility>?,
            onResult: (Boolean) -> Unit,
        ) {
            val source = bluesky ?: return onResult(false)
            var next: KagariContentFilters? = null
            scope.kagariSubmit(
                busy = { saving = it },
                onResult = { ok ->
                    next?.takeIf { ok }?.let { filters = UiState.Success(it) }
                    onResult(ok)
                },
            ) {
                next =
                    source.kagariService().kagariUpdateContentFilters(
                        accountKey,
                        adultContentEnabled = adultContentEnabled,
                        label = label,
                    )
            }
        }
        return object : KagariContentFiltersState {
            override val filters: UiState<KagariContentFilters> = filters
            override val saving: Boolean = saving

            override fun setAdultContentEnabled(
                enabled: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                update(adultContentEnabled = enabled, label = null, onResult = onResult)
            }

            override fun setLabelVisibility(
                label: KagariContentLabel,
                visibility: KagariLabelVisibility,
                onResult: (Boolean) -> Unit,
            ) {
                update(adultContentEnabled = null, label = label to visibility, onResult = onResult)
            }
        }
    }
}

@Immutable
public interface KagariContentFiltersState {
    public val filters: UiState<KagariContentFilters>
    public val saving: Boolean

    public fun setAdultContentEnabled(
        enabled: Boolean,
        onResult: (Boolean) -> Unit,
    )

    public fun setLabelVisibility(
        label: KagariContentLabel,
        visibility: KagariLabelVisibility,
        onResult: (Boolean) -> Unit,
    )
}
