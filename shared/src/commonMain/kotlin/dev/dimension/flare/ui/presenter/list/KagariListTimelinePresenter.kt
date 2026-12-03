package dev.dimension.flare.ui.presenter.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.dimension.flare.data.model.IconType
import dev.dimension.flare.data.model.tab.TimelineSpec
import dev.dimension.flare.data.model.tab.toUiTimelineTabItem
import dev.dimension.flare.data.platform.CommonTimelineSpecs
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiText
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.TimelineItemPresenter
import dev.dimension.flare.web.shared.WebPresenter

@WebPresenter("kagariListTimeline")
public class KagariListTimelinePresenter(
    private val accountKey: MicroBlogKey,
    private val listId: String,
    private val title: String,
) : PresenterBase<TimelineItemPresenter.State>() {
    private val delegate by lazy {
        TimelineItemPresenter(
            CommonTimelineSpecs.list
                .candidate(
                    data = TimelineSpec.AccountResourceData(accountKey = accountKey, resourceId = listId),
                    title = UiText.Raw(title),
                    icon = IconType.Material(UiIcon.List),
                ).toUiTimelineTabItem(),
        )
    }

    @Composable
    override fun body(): TimelineItemPresenter.State = remember { delegate }.body()
}
