package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.bluesky.KagariContentFilters
import dev.dimension.flare.data.datasource.bluesky.KagariContentFiltersChange
import dev.dimension.flare.data.datasource.bluesky.KagariContentLabel
import dev.dimension.flare.data.datasource.bluesky.KagariLabelVisibility
import dev.dimension.flare.data.datasource.bluesky.KagariLabeler
import dev.dimension.flare.data.datasource.bluesky.kagariContentFiltersFor
import dev.dimension.flare.data.datasource.bluesky.kagariLabelersFor
import dev.dimension.flare.data.datasource.bluesky.kagariLoadContentFilters
import dev.dimension.flare.data.datasource.bluesky.kagariLoadLabelers
import dev.dimension.flare.data.datasource.bluesky.kagariUpdateContentFilters
import dev.dimension.flare.data.datasource.microblog.KagariCachedMenus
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
import kotlinx.coroutines.launch

public class KagariContentFiltersPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariContentFiltersState>() {
    private val scope by koinInject<CoroutineScope>()
    private val accountService: AccountService by koinInject()

    @Composable
    override fun body(): KagariContentFiltersState {
        val bluesky = accountService.rememberKagariBluesky(AccountType.Specific(accountKey))
        var filters by remember { mutableStateOf<UiState<KagariContentFilters>>(UiState.Loading()) }
        var labelers by remember { mutableStateOf(kagariLabelersFor(accountKey).orEmpty()) }
        var saving by remember { mutableStateOf(false) }
        var attempt by remember { mutableIntStateOf(0) }
        LaunchedEffect(bluesky, attempt) {
            val source = bluesky ?: return@LaunchedEffect
            filters = UiState.Loading()
            filters = kagariLoadState { source.pdsService().kagariLoadContentFilters(accountKey) }
            runCatching { source.pdsService().kagariLoadLabelers(accountKey) }
                .onSuccess { labelers = it }
        }

        fun update(
            change: KagariContentFiltersChange,
            onResult: (Boolean) -> Unit,
        ) {
            val source = bluesky ?: return onResult(false)
            scope.kagariSubmit(
                busy = { saving = it },
                onResult = { ok ->
                    kagariContentFiltersFor(accountKey)?.let { filters = UiState.Success(it) }
                    kagariLabelersFor(accountKey)?.let { labelers = it }
                    onResult(ok)
                },
            ) {
                source.pdsService().kagariUpdateContentFilters(accountKey, change)
                if (change is KagariContentFiltersChange.Subscription && change.subscribed) {
                    runCatching { source.pdsService().kagariLoadLabelers(accountKey, listOf(change.labelerDid)) }
                    runCatching { KagariCachedMenus(AccountType.Specific(accountKey)).forgetTimelines() }
                }
            }
        }
        return object : KagariContentFiltersState {
            override val filters: UiState<KagariContentFilters> = filters
            override val labelers: Map<String, KagariLabeler> = labelers
            override val saving: Boolean = saving

            override fun retry() {
                attempt++
            }

            override fun setAdultContentEnabled(
                enabled: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                update(KagariContentFiltersChange.Adult(enabled), onResult)
            }

            override fun setLabelVisibility(
                label: KagariContentLabel,
                visibility: KagariLabelVisibility,
                onResult: (Boolean) -> Unit,
            ) {
                update(KagariContentFiltersChange.GlobalLabel(label, visibility), onResult)
            }

            override fun setLabelerLabelVisibility(
                labelerDid: String,
                identifier: String,
                visibility: KagariLabelVisibility,
                onResult: (Boolean) -> Unit,
            ) {
                update(KagariContentFiltersChange.LabelerLabel(labelerDid, identifier, visibility), onResult)
            }

            override fun setLabelerSubscribed(
                labelerDid: String,
                subscribed: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                update(KagariContentFiltersChange.Subscription(labelerDid, subscribed), onResult)
            }

            override fun loadLabeler(labelerDid: String) {
                val source = bluesky ?: return
                if (labelers.containsKey(labelerDid)) return
                scope.launch {
                    runCatching { source.pdsService().kagariLoadLabelers(accountKey, listOf(labelerDid)) }
                        .onSuccess { labelers = it }
                }
            }
        }
    }
}

@Immutable
public interface KagariContentFiltersState {
    public fun retry()

    public val filters: UiState<KagariContentFilters>
    public val labelers: Map<String, KagariLabeler>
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

    public fun setLabelerLabelVisibility(
        labelerDid: String,
        identifier: String,
        visibility: KagariLabelVisibility,
        onResult: (Boolean) -> Unit,
    )

    public fun setLabelerSubscribed(
        labelerDid: String,
        subscribed: Boolean,
        onResult: (Boolean) -> Unit,
    )

    public fun loadLabeler(labelerDid: String)
}
