package dev.dimension.flare.ui.presenter.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.data.datasource.microblog.KagariSearchKind
import dev.dimension.flare.data.datasource.microblog.kagariCanMix
import dev.dimension.flare.data.datastore.model.KagariSearchTab
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Immutable
public data class KagariWebSearchTab(
    val key: String,
    val mixed: Boolean,
    val kind: KagariSearchKind?,
    val profile: UiProfile?,
)

@Immutable
public interface KagariWebSearchTabsState {
    public val tabs: ImmutableList<KagariWebSearchTab>
    public val selectedIndex: Int
    public val users: PagingState<UiProfile>
    public val status: PagingState<UiTimelineV2>
    public val searching: Boolean
    public val hasNoResults: Boolean

    public fun select(index: Int)

    public fun search(query: String)

    public suspend fun refreshSuspend()
}

@WebPresenter("kagariSearchTabs")
public class KagariWebSearchTabsPresenter(
    private val preferredAccountKey: MicroBlogKey?,
    private val initialQuery: String,
) : PresenterBase<KagariWebSearchTabsState>() {
    @Composable
    override fun body(): KagariWebSearchTabsState {
        val inner = remember { KagariSearchTabsPresenter(preferredAccountKey, initialQuery) }
        val state = inner.body()
        val tabs =
            remember(state.tabs) {
                state.tabs
                    .map { item ->
                        when (item) {
                            is KagariSearchTabItem.Single -> KagariWebSearchTab(item.key, false, item.tab.kind, item.profile)
                            KagariSearchTabItem.Mixed -> KagariWebSearchTab(item.key, true, null, null)
                        }
                    }.toImmutableList()
            }
        return object : KagariWebSearchTabsState {
            override val tabs = tabs
            override val selectedIndex = state.selectedIndex
            override val users = state.users
            override val status = state.status
            override val searching = state.searching
            override val hasNoResults = state.hasNoResults

            override fun select(index: Int) {
                state.select(index)
            }

            override fun search(query: String) {
                state.search(query)
            }

            override suspend fun refreshSuspend() {
                state.refreshSuspend()
            }
        }
    }
}

@Immutable
public data class KagariWebSearchEditTab(
    val key: String,
    val accountKey: MicroBlogKey,
    val kind: KagariSearchKind,
    val mixed: Boolean,
    val canMix: Boolean,
    val profile: UiProfile?,
)

@Immutable
public data class KagariWebSearchAccount(
    val profile: UiProfile,
    val addableKinds: ImmutableList<KagariSearchKind>,
)

@Immutable
public interface KagariWebSearchTabsEditState {
    public val loaded: Boolean
    public val dirty: Boolean
    public val tabs: ImmutableList<KagariWebSearchEditTab>
    public val accounts: ImmutableList<KagariWebSearchAccount>
    public val mixedTabEnabled: Boolean

    public fun add(
        accountKey: MicroBlogKey,
        kind: KagariSearchKind,
    )

    public fun remove(index: Int)

    public fun move(
        from: Int,
        to: Int,
    )

    public fun setMixed(
        index: Int,
        mixed: Boolean,
    )

    public fun setMixedTabEnabled(enabled: Boolean)

    public fun reset()

    public fun save()
}

@WebPresenter("kagariSearchTabsEdit")
public class KagariWebSearchTabsEditPresenter : PresenterBase<KagariWebSearchTabsEditState>() {
    @Composable
    override fun body(): KagariWebSearchTabsEditState {
        val inner = remember { KagariSearchTabsEditPresenter() }
        val state = inner.body()
        var draftTabs by remember { mutableStateOf<List<KagariSearchTab>?>(null) }
        var draftMixedTabEnabled by remember { mutableStateOf<Boolean?>(null) }
        val tabs = draftTabs ?: state.tabs
        val mixedTabEnabled = draftMixedTabEnabled ?: state.mixedTabEnabled
        val options = state.accountOptions
        val webTabs =
            remember(tabs, state.profiles) {
                tabs
                    .map { tab ->
                        KagariWebSearchEditTab(
                            key = "${tab.accountKey}_${tab.kind.name}",
                            accountKey = tab.accountKey,
                            kind = tab.kind,
                            mixed = tab.kind.kagariCanMix() && tab.mixed == true,
                            canMix = tab.kind.kagariCanMix(),
                            profile = state.profiles[tab.accountKey],
                        )
                    }.toImmutableList()
            }
        val accounts =
            remember(options, tabs) {
                options
                    .map { option ->
                        KagariWebSearchAccount(
                            profile = option.profile,
                            addableKinds =
                                option.kinds
                                    .filter { kind -> tabs.none { it.accountKey == option.profile.key && it.kind == kind } }
                                    .toImmutableList(),
                        )
                    }.toImmutableList()
            }

        fun edit(block: (List<KagariSearchTab>) -> List<KagariSearchTab>) {
            draftTabs = block(draftTabs ?: state.tabs)
        }

        return object : KagariWebSearchTabsEditState {
            override val loaded = state.loaded
            override val dirty =
                (draftTabs != null && draftTabs != state.tabs) ||
                    (draftMixedTabEnabled != null && draftMixedTabEnabled != state.mixedTabEnabled)
            override val tabs = webTabs
            override val accounts = accounts
            override val mixedTabEnabled = mixedTabEnabled

            override fun add(
                accountKey: MicroBlogKey,
                kind: KagariSearchKind,
            ) {
                val option = options.firstOrNull { it.profile.key == accountKey } ?: return
                if (kind !in option.kinds) return
                edit { current ->
                    if (current.any { it.accountKey == accountKey && it.kind == kind }) current else current + option.newTab(kind)
                }
            }

            override fun remove(index: Int) {
                edit { current -> current.filterIndexed { position, _ -> position != index } }
            }

            override fun move(
                from: Int,
                to: Int,
            ) {
                edit { current ->
                    if (from !in current.indices || to !in current.indices || from == to) {
                        current
                    } else {
                        current.toMutableList().apply { add(to, removeAt(from)) }
                    }
                }
            }

            override fun setMixed(
                index: Int,
                mixed: Boolean,
            ) {
                edit { current ->
                    current.mapIndexed { position, tab ->
                        if (position == index && tab.kind.kagariCanMix()) tab.copy(mixed = mixed) else tab
                    }
                }
            }

            override fun setMixedTabEnabled(enabled: Boolean) {
                draftMixedTabEnabled = enabled
            }

            override fun reset() {
                draftTabs = null
                draftMixedTabEnabled = null
            }

            override fun save() {
                if (!state.loaded) return
                state.save(draftTabs ?: state.tabs, draftMixedTabEnabled ?: state.mixedTabEnabled)
            }
        }
    }
}
