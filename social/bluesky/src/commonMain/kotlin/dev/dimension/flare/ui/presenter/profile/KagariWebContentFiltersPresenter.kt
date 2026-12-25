package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datasource.bluesky.KagariContentLabel
import dev.dimension.flare.data.datasource.bluesky.KagariLabelVisibility
import dev.dimension.flare.data.datasource.microblog.KAGARI_BLUESKY_MODERATION_DID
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
            remember(state.filters, state.labelers) {
                state.filters.map { filters ->
                    val order = listOf(KAGARI_BLUESKY_MODERATION_DID) + filters.subscribedLabelers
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
                        labelers =
                            state.labelers.values
                                .sortedBy { labeler -> order.indexOf(labeler.did).takeIf { it >= 0 } ?: Int.MAX_VALUE }
                                .map { labeler ->
                                    KagariWebLabeler(
                                        did = labeler.did,
                                        name = labeler.name,
                                        handle = labeler.handle,
                                        avatar = labeler.avatar,
                                        description = labeler.description,
                                        subscribed = filters.isSubscribed(labeler.did),
                                        fixed = labeler.did == KAGARI_BLUESKY_MODERATION_DID,
                                        labels =
                                            labeler.definitions.map { definition ->
                                                KagariWebLabelerLabel(
                                                    identifier = definition.identifier,
                                                    name = definition.name,
                                                    description = definition.description,
                                                    visibility = filters.visibility(labeler.did, definition).name,
                                                    lockedByAdult = definition.adultOnly && !filters.adultContentEnabled,
                                                )
                                            },
                                    )
                                },
                    )
                }
            }
        return object : KagariWebContentFiltersState {
            override val filters: UiState<KagariWebContentFilters> = filters
            override val labelerFailed: Boolean = state.labelerFailed
            override val saving: Boolean = state.saving

            override fun retry() {
                state.retry()
            }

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

            override fun setLabelerLabelVisibility(
                labelerDid: String,
                identifier: String,
                visibility: String,
                onResult: (Boolean) -> Unit,
            ) {
                val next = KagariLabelVisibility.entries.firstOrNull { it.name == visibility } ?: return onResult(false)
                state.setLabelerLabelVisibility(labelerDid, identifier, next, onResult)
            }

            override fun setLabelerSubscribed(
                labelerDid: String,
                subscribed: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                state.setLabelerSubscribed(labelerDid, subscribed, onResult)
            }

            override fun loadLabeler(labelerDid: String) {
                state.loadLabeler(labelerDid)
            }
        }
    }
}

@Immutable
public data class KagariWebContentFilters(
    val adultContentEnabled: Boolean,
    val labels: List<KagariWebContentLabel>,
    val labelers: List<KagariWebLabeler>,
)

@Immutable
public data class KagariWebContentLabel(
    val value: String,
    val visibility: String,
    val lockedByAdult: Boolean,
)

@Immutable
public data class KagariWebLabeler(
    val did: String,
    val name: String,
    val handle: String,
    val avatar: String?,
    val description: String?,
    val subscribed: Boolean,
    val fixed: Boolean,
    val labels: List<KagariWebLabelerLabel>,
)

@Immutable
public data class KagariWebLabelerLabel(
    val identifier: String,
    val name: String,
    val description: String,
    val visibility: String,
    val lockedByAdult: Boolean,
)

@Immutable
public interface KagariWebContentFiltersState {
    public val filters: UiState<KagariWebContentFilters>
    public val labelerFailed: Boolean
    public val saving: Boolean

    public fun retry()

    public fun setAdultContentEnabled(
        enabled: Boolean,
        onResult: (Boolean) -> Unit,
    )

    public fun setLabelVisibility(
        value: String,
        visibility: String,
        onResult: (Boolean) -> Unit,
    )

    public fun setLabelerLabelVisibility(
        labelerDid: String,
        identifier: String,
        visibility: String,
        onResult: (Boolean) -> Unit,
    )

    public fun setLabelerSubscribed(
        labelerDid: String,
        subscribed: Boolean,
        onResult: (Boolean) -> Unit,
    )

    public fun loadLabeler(labelerDid: String)
}
