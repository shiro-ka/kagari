package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datasource.bluesky.KagariContentLabel
import dev.dimension.flare.data.datasource.bluesky.KagariLabelVisibility
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariContentFilters")
public class KagariWebContentFiltersPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariWebContentFiltersState>() {
    @Composable
    override fun body(): KagariWebContentFiltersState {
        val inner = remember(accountKey) { KagariContentFiltersPresenter(accountKey) }
        val state = inner.body()
        val filters =
            remember(state.filters) {
                state.filters.map { filters ->
                    KagariWebContentFilters(
                        adultContentEnabled = filters.adultContentEnabled,
                        labels =
                            KagariContentLabel.entries.map {
                                KagariWebContentLabel(
                                    value = it.value,
                                    visibility = filters.visibility(it).name,
                                    lockedByAdult = it.adultOnly && !filters.adultContentEnabled,
                                )
                            },
                    )
                }
            }
        return object : KagariWebContentFiltersState {
            override val filters: UiState<KagariWebContentFilters> = filters
            override val saving: Boolean = state.saving

            override fun setAdultContentEnabled(
                enabled: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                state.setAdultContentEnabled(enabled, onResult)
            }

            override fun setLabelVisibility(
                value: String,
                visibility: String,
                onResult: (Boolean) -> Unit,
            ) {
                val label = KagariContentLabel.entries.firstOrNull { it.value == value } ?: return onResult(false)
                val next = KagariLabelVisibility.entries.firstOrNull { it.name == visibility } ?: return onResult(false)
                state.setLabelVisibility(label, next, onResult)
            }
        }
    }
}

@Immutable
public data class KagariWebContentFilters(
    val adultContentEnabled: Boolean,
    val labels: List<KagariWebContentLabel>,
)

@Immutable
public data class KagariWebContentLabel(
    val value: String,
    val visibility: String,
    val lockedByAdult: Boolean,
)

@Immutable
public interface KagariWebContentFiltersState {
    public val filters: UiState<KagariWebContentFilters>
    public val saving: Boolean

    public fun setAdultContentEnabled(
        enabled: Boolean,
        onResult: (Boolean) -> Unit,
    )

    public fun setLabelVisibility(
        value: String,
        visibility: String,
        onResult: (Boolean) -> Unit,
    )
}
