package dev.dimension.flare.ui.presenter.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import dev.dimension.flare.data.model.tab.kagariAddDeck
import dev.dimension.flare.data.model.tab.kagariRemoveDeck
import dev.dimension.flare.data.model.tab.kagariRenameDeck
import dev.dimension.flare.data.model.tab.kagariSwitchDeck
import dev.dimension.flare.data.model.tab.kagariSyncedDecks
import dev.dimension.flare.data.repository.SettingsRepository
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.collectAsUiState
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Immutable
public data class UiKagariDeck(
    val id: String,
    val name: String,
    val active: Boolean,
    val columnCount: Int,
)

@WebPresenter("kagariDecks")
public class KagariDecksPresenter : PresenterBase<KagariDecksState>() {
    private val settingsRepository: SettingsRepository by koinInject()
    private val scope: CoroutineScope by koinInject()

    private val decksFlow by lazy {
        settingsRepository.tabSettingsV2.map { settings ->
            val (decks, activeId) = settings.kagariSyncedDecks()
            decks
                .map { deck ->
                    UiKagariDeck(
                        id = deck.id,
                        name = deck.name,
                        active = deck.id == activeId,
                        columnCount = deck.slots.size,
                    )
                }.toImmutableList()
        }
    }

    @Composable
    override fun body(): KagariDecksState {
        val decks by remember { decksFlow }.collectAsUiState()
        return object : KagariDecksState {
            override val decks: UiState<ImmutableList<UiKagariDeck>> = decks

            override fun switchTo(id: String) {
                scope.launch { settingsRepository.updateTabSettingsV2 { kagariSwitchDeck(id) } }
            }

            override fun addFromCurrent(name: String) {
                scope.launch { settingsRepository.updateTabSettingsV2 { kagariAddDeck(name) } }
            }

            override fun rename(
                id: String,
                name: String,
            ) {
                scope.launch { settingsRepository.updateTabSettingsV2 { kagariRenameDeck(id, name) } }
            }

            override fun remove(id: String) {
                scope.launch { settingsRepository.updateTabSettingsV2 { kagariRemoveDeck(id) } }
            }
        }
    }
}

@Immutable
public interface KagariDecksState {
    public val decks: UiState<ImmutableList<UiKagariDeck>>

    public fun switchTo(id: String)

    public fun addFromCurrent(name: String)

    public fun rename(
        id: String,
        name: String,
    )

    public fun remove(id: String)
}
