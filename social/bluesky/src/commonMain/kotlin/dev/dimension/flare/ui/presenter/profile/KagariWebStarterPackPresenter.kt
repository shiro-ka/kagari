package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datasource.bluesky.KagariStarterPackDetail
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariStarterPack")
public class KagariWebStarterPackPresenter(
    private val accountKey: MicroBlogKey,
    private val uri: String,
) : PresenterBase<KagariWebStarterPackState>() {
    @Composable
    override fun body(): KagariWebStarterPackState {
        val pack = remember(accountKey, uri) { KagariStarterPackPresenter(accountKey, uri) }
        val state = pack.body()
        return object : KagariWebStarterPackState {
            override val detail: UiState<KagariStarterPackDetail> = state.detail
            override val followedKeys: List<String> = state.followed.map { it.toString() }
            override val followingKeys: List<String> = state.following.map { it.toString() }
            override val notFollowingCount: Int = state.notFollowingCount

            override fun refresh() {
                state.refresh()
            }

            override fun follow(
                userKey: String,
                onResult: (Int) -> Unit,
            ) {
                val key =
                    state.detail
                        .takeSuccess()
                        ?.members
                        ?.firstOrNull { it.profile.key.toString() == userKey }
                        ?.profile
                        ?.key ?: return onResult(1)
                state.follow(key, onResult)
            }

            override fun followAll(onResult: (Int) -> Unit) {
                state.followAll(onResult)
            }
        }
    }
}

@Immutable
public interface KagariWebStarterPackState {
    public val detail: UiState<KagariStarterPackDetail>
    public val followedKeys: List<String>
    public val followingKeys: List<String>
    public val notFollowingCount: Int

    public fun refresh()

    public fun follow(
        userKey: String,
        onResult: (Int) -> Unit,
    )

    public fun followAll(onResult: (Int) -> Unit)
}
