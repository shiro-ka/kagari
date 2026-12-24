package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datasource.bluesky.KagariMuteWord
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@WebPresenter("kagariMuteWords")
public class KagariWebMuteWordsPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariWebMuteWordsState>() {
    @Composable
    override fun body(): KagariWebMuteWordsState {
        val inner = remember(accountKey) { KagariMuteWordsPresenter(accountKey) }
        val state = inner.body()
        val words =
            remember(state.words) {
                state.words.map { list ->
                    list.map {
                        KagariWebMuteWord(
                            value = it.value,
                            tagOnly = it.tagOnly,
                            excludeFollowing = it.excludeFollowing,
                            expiresAtMillis = it.expiresAt?.toEpochMilliseconds(),
                        )
                    }
                }
            }
        return object : KagariWebMuteWordsState {
            override val words: UiState<List<KagariWebMuteWord>> = words
            override val saving: Boolean = state.saving

            override fun retry() {
                state.retry()
            }

            override fun add(
                value: String,
                tagOnly: Boolean,
                excludeFollowing: Boolean,
                durationHours: Int,
                onResult: (Boolean) -> Unit,
            ) {
                val trimmed = value.trim()
                if (trimmed.isEmpty()) return onResult(false)
                state.add(
                    KagariMuteWord(
                        id = null,
                        value = trimmed,
                        tagOnly = tagOnly,
                        excludeFollowing = excludeFollowing,
                        expiresAt = if (durationHours > 0) Clock.System.now() + durationHours.hours else null,
                    ),
                    onResult,
                )
            }

            override fun remove(
                value: String,
                tagOnly: Boolean,
                onResult: (Boolean) -> Unit,
            ) {
                val word =
                    state.words.takeSuccess()?.firstOrNull { it.value == value && it.tagOnly == tagOnly }
                        ?: return onResult(false)
                state.remove(word, onResult)
            }
        }
    }
}

@Immutable
public data class KagariWebMuteWord(
    val value: String,
    val tagOnly: Boolean,
    val excludeFollowing: Boolean,
    val expiresAtMillis: Long?,
)

@Immutable
public interface KagariWebMuteWordsState {
    public val words: UiState<List<KagariWebMuteWord>>
    public val saving: Boolean

    public fun retry()

    public fun add(
        value: String,
        tagOnly: Boolean,
        excludeFollowing: Boolean,
        durationHours: Int,
        onResult: (Boolean) -> Unit,
    )

    public fun remove(
        value: String,
        tagOnly: Boolean,
        onResult: (Boolean) -> Unit,
    )
}
