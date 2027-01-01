package dev.dimension.flare.ui.presenter.home

import dev.dimension.flare.data.model.tab.UiTimelineTabItem
import dev.dimension.flare.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import kotlin.native.HiddenFromObjC

@Single
@HiddenFromObjC
public class KagariHomeTabsDraft internal constructor(
    private val settingsRepository: SettingsRepository,
    private val coroutineScope: CoroutineScope,
) {
    public fun keep(tabs: List<UiTimelineTabItem>) {
        settingsRepository.kagariKeepHomeTabs(tabs)
    }

    public fun save() {
        coroutineScope.launch { settingsRepository.kagariEditDecks() }
    }
}
