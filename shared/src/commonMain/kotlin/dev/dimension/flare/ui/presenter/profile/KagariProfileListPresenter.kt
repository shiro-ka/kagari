package dev.dimension.flare.ui.presenter.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.toPagingState
import dev.dimension.flare.data.datasource.microblog.KagariProfileListKind
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiList
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.route.KagariFeedRoute
import dev.dimension.flare.ui.route.KagariListRoute
import dev.dimension.flare.ui.route.KagariModListRoute
import dev.dimension.flare.ui.route.KagariStarterPackRoute
import dev.dimension.flare.ui.route.toUri
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.flow.Flow

@WebPresenter(name = "kagariProfileList", creatable = false)
public class KagariProfileListPresenter : PresenterBase<KagariProfileListState> {
    public val kind: KagariProfileListKind
    public val accountKey: MicroBlogKey
    private val source: Flow<PagingData<UiList>>

    public constructor(
        kind: KagariProfileListKind,
        accountKey: MicroBlogKey,
        source: Flow<PagingData<UiList>>,
    ) : super() {
        this.kind = kind
        this.accountKey = accountKey
        this.source = source
    }

    @Composable
    override fun body(): KagariProfileListState {
        val scope = rememberCoroutineScope()
        val items =
            remember(source) { source.cachedIn(scope) }
                .collectAsLazyPagingItems()
                .toPagingState()
        return object : KagariProfileListState {
            override val kind: KagariProfileListKind = this@KagariProfileListPresenter.kind
            override val items: PagingState<UiList> = items
        }
    }
}

@Immutable
public interface KagariProfileListState {
    public val kind: KagariProfileListKind
    public val items: PagingState<UiList>
}

public fun KagariProfileListPresenter.kagariItemUrl(item: UiList): String =
    when (kind) {
        KagariProfileListKind.Feeds -> KagariFeedRoute(accountKey = accountKey, uri = item.id)
        KagariProfileListKind.Lists ->
            if ((item as? UiList.List)?.kagariModeration == true) {
                KagariModListRoute(accountKey = accountKey, uri = item.id)
            } else {
                KagariListRoute(accountKey = accountKey, uri = item.id, title = item.title)
            }
        KagariProfileListKind.StarterPacks -> KagariStarterPackRoute(accountKey = accountKey, uri = item.id)
    }.toUri()
