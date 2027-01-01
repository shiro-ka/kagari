package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datasource.xqt.KagariTwitterProfileDraft
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariTwitterProfileEdit")
public class KagariTwitterWebProfileEditPresenter(
    private val accountKey: MicroBlogKey,
) : PresenterBase<KagariTwitterWebProfileEditState>() {
    @Composable
    override fun body(): KagariTwitterWebProfileEditState {
        val editor = remember(accountKey) { KagariTwitterProfileEditPresenter(accountKey) }
        val state = editor.body()
        return object : KagariTwitterWebProfileEditState {
            override val draft: UiState<KagariTwitterProfileDraft> = state.draft
            override val saving: Boolean = state.saving

            override fun refresh() {
                state.refresh()
            }

            override fun save(
                name: String,
                description: String,
                location: String,
                url: String,
                imagesJson: String,
                onResult: (Boolean) -> Unit,
            ) {
                val before = state.draft.takeSuccess() ?: return onResult(false)
                val after =
                    before.copy(
                        name = name,
                        description = description,
                        location = location,
                        url = url,
                    )
                val images = runCatching { kagariDecodeWebProfileImages(imagesJson) }.getOrNull() ?: return onResult(false)
                state.save(after, images, onResult)
            }
        }
    }
}

@Immutable
public interface KagariTwitterWebProfileEditState {
    public val draft: UiState<KagariTwitterProfileDraft>
    public val saving: Boolean

    public fun refresh()

    public fun save(
        name: String,
        description: String,
        location: String,
        url: String,
        imagesJson: String,
        onResult: (Boolean) -> Unit,
    )
}
