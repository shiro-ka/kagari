package dev.dimension.flare.ui.presenter.home.misskey

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.isRefreshing
import dev.dimension.flare.data.model.IconType
import dev.dimension.flare.data.model.tab.TimelineSpec
import dev.dimension.flare.data.model.tab.toUiTimelineTabItem
import dev.dimension.flare.data.platform.MisskeyPlatformSpec
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiList
import dev.dimension.flare.ui.model.UiText
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.TimelineItemPresenter
import dev.dimension.flare.ui.presenter.list.AntennasListPresenter
import dev.dimension.flare.web.shared.WebPresenter

public interface KagariWebAntennasState {
    public val items: PagingState<UiList.Antenna>
    public val isRefreshing: Boolean

    public fun refresh()
}

@WebPresenter("kagariWebAntennas")
public class KagariWebAntennasPresenter(
    private val accountType: AccountType,
) : PresenterBase<KagariWebAntennasState>() {
    private val delegate by lazy { AntennasListPresenter(accountType) }

    @Composable
    override fun body(): KagariWebAntennasState {
        val state = remember { delegate }.body()
        return object : KagariWebAntennasState {
            override val items: PagingState<UiList.Antenna> = state.data
            override val isRefreshing: Boolean = state.data.isRefreshing

            override fun refresh() {
                state.refresh()
            }
        }
    }
}

public enum class KagariWebChannelListType {
    Following,
    Favorites,
    Owned,
    Featured,
}

public interface KagariWebChannelsState {
    public val listType: KagariWebChannelListType
    public val items: PagingState<UiList.Channel>
    public val isRefreshing: Boolean

    public fun setListType(listType: KagariWebChannelListType)

    public fun refresh()

    public fun toggleFollow(
        index: Int,
        id: String,
    )

    public fun toggleFavorite(
        index: Int,
        id: String,
    )
}

@WebPresenter("kagariWebChannels")
public class KagariWebChannelsPresenter(
    private val accountType: AccountType,
) : PresenterBase<KagariWebChannelsState>() {
    private val delegate by lazy { MisskeyChannelListPresenter(accountType) }

    @Composable
    override fun body(): KagariWebChannelsState {
        val state = remember { delegate }.body()
        return object : KagariWebChannelsState {
            override val listType: KagariWebChannelListType = KagariWebChannelListType.valueOf(state.type.name)
            override val items: PagingState<UiList.Channel> = state.data
            override val isRefreshing: Boolean = state.data.isRefreshing

            override fun setListType(listType: KagariWebChannelListType) {
                state.setType(MisskeyChannelListPresenter.State.Type.valueOf(listType.name))
            }

            override fun refresh() {
                state.refresh()
            }

            override fun toggleFollow(
                index: Int,
                id: String,
            ) {
                val channel = state.data.channelAt(index, id) ?: return
                if (channel.isFollowing == true) state.unfollow(channel) else state.follow(channel)
            }

            override fun toggleFavorite(
                index: Int,
                id: String,
            ) {
                val channel = state.data.channelAt(index, id) ?: return
                if (channel.isFavorited == true) state.unfavorite(channel) else state.favorite(channel)
            }
        }
    }
}

@WebPresenter("kagariAntennaTimeline")
public class KagariAntennaTimelinePresenter(
    private val accountKey: MicroBlogKey,
    private val antennaId: String,
) : PresenterBase<TimelineItemPresenter.State>() {
    private val delegate by lazy {
        TimelineItemPresenter(
            MisskeyPlatformSpec.antennaTimelineSpec
                .candidate(
                    data = TimelineSpec.AccountResourceData(accountKey = accountKey, resourceId = antennaId),
                    title = UiText.Raw(""),
                    icon = IconType.Material(UiIcon.Rss),
                ).toUiTimelineTabItem(),
        )
    }

    @Composable
    override fun body(): TimelineItemPresenter.State = remember { delegate }.body()
}

@WebPresenter("kagariChannelTimeline")
public class KagariChannelTimelinePresenter(
    private val accountKey: MicroBlogKey,
    private val channelId: String,
) : PresenterBase<TimelineItemPresenter.State>() {
    private val delegate by lazy {
        TimelineItemPresenter(
            MisskeyPlatformSpec.channelTimelineSpec
                .candidate(
                    data = TimelineSpec.AccountResourceData(accountKey = accountKey, resourceId = channelId),
                    title = UiText.Raw(""),
                    icon = IconType.Material(UiIcon.Channel),
                ).toUiTimelineTabItem(),
        )
    }

    @Composable
    override fun body(): TimelineItemPresenter.State = remember { delegate }.body()
}

private fun PagingState<UiList.Channel>.channelAt(
    index: Int,
    id: String,
): UiList.Channel? {
    val loaded = this as? PagingState.Success ?: return null
    loaded.peek(index)?.takeIf { it.id == id }?.let { return it }
    return (0 until loaded.itemCount).firstNotNullOfOrNull { position -> loaded.peek(position)?.takeIf { it.id == id } }
}
