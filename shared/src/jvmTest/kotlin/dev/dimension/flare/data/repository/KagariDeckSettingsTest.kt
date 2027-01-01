package dev.dimension.flare.data.repository

import androidx.room3.Room
import dev.dimension.flare.createTestFileSystem
import dev.dimension.flare.createTestRootPath
import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.createDatabaseDriver
import dev.dimension.flare.data.datastore.AppDataStore
import dev.dimension.flare.data.datastore.model.HomeTimelinePosition
import dev.dimension.flare.data.io.OkioFileStorage
import dev.dimension.flare.data.model.IconType
import dev.dimension.flare.data.model.tab.KAGARI_FIRST_DECK_ID
import dev.dimension.flare.data.model.tab.TimelineResolver
import dev.dimension.flare.data.model.tab.TimelineSlot
import dev.dimension.flare.data.model.tab.TimelineSlotContent
import dev.dimension.flare.data.model.tab.TimelineSourceRef
import dev.dimension.flare.data.model.tab.kagariAddDeck
import dev.dimension.flare.data.model.tab.kagariSwitchDeck
import dev.dimension.flare.deleteTestRootPath
import dev.dimension.flare.memoryDatabaseBuilder
import dev.dimension.flare.testPlatformRuntimeData
import dev.dimension.flare.ui.model.TimelineReadingPosition
import dev.dimension.flare.ui.model.UiIcon
import dev.dimension.flare.ui.model.UiText
import dev.dimension.flare.unavailableAccountService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class KagariDeckSettingsTest {
    private fun slot(id: String) =
        TimelineSlot(
            id = id,
            content =
                TimelineSlotContent.Source(
                    TimelineSourceRef(
                        id = "source-$id",
                        specId = "spec",
                        title = UiText.Raw(id),
                        icon = IconType.Material(UiIcon.Rss),
                        data = id,
                    ),
                ),
        )

    private fun check(block: suspend (SettingsRepository, AppDataStore) -> Unit) =
        runBlocking {
            val root = createTestRootPath()
            val storage = OkioFileStorage(createTestFileSystem(), root)
            val cache =
                Room
                    .memoryDatabaseBuilder<CacheDatabase>()
                    .setDriver(createDatabaseDriver())
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .build()
            try {
                val data = AppDataStore(storage)
                val settings =
                    SettingsRepository(storage, data, TimelineResolver(testPlatformRuntimeData(), unavailableAccountService()), cache)
                settings.updateTabSettingsV2 {
                    copy(homeSlots = listOf(slot("a"), slot("b"))).kagariAddDeck("second").copy(homeSlots = listOf(slot("c")))
                }
                block(settings, data)
            } finally {
                cache.close()
                deleteTestRootPath(root)
            }
        }

    private suspend fun SettingsRepository.columns() = tabSettingsV2.first().homeSlots.map { it.id }

    private suspend fun SettingsRepository.secondDeck() = tabSettingsV2.first().kagariDecks.last().id

    @Test
    fun switchingDecksKeepsTheReadingPositions() =
        check { settings, data ->
            settings.updateTabSettingsV2 { kagariSwitchDeck(KAGARI_FIRST_DECK_ID) }
            data.homeTimelinePreferences.updateData {
                it.copy(positions = mapOf("a" to HomeTimelinePosition("a", TimelineReadingPosition(5, 0.0), 1)))
            }
            val second = settings.secondDeck()
            settings.updateTabSettingsV2 { kagariSwitchDeck(second) }
            assertEquals(setOf("a"), data.homeTimelinePreferences.data.first().positions.keys)
            settings.updateTabSettingsV2 { kagariSwitchDeck(KAGARI_FIRST_DECK_ID) }
            settings.updateTabSettingsV2 { copy(homeSlots = listOf(slot("b"))) }
            assertEquals(emptySet(), data.homeTimelinePreferences.data.first().positions.keys)
        }

    @Test
    fun removingASubscriptionRemovesItsColumnFromEveryDeck() =
        check { settings, _ ->
            settings.removeHomeTimelineTabBySourceId("source-a")
            settings.updateTabSettingsV2 { kagariSwitchDeck(KAGARI_FIRST_DECK_ID) }
            assertEquals(listOf("b"), settings.columns())
        }

    @Test
    fun unsavedColumnsGoToTheDeckTheyWereEditedIn() =
        check { settings, _ ->
            settings.kagariEditDecks { kagariSwitchDeck(KAGARI_FIRST_DECK_ID) }
            val edited = settings.homeTimelineTabs.first().filter { it.id == "a" }
            val second = settings.secondDeck()
            settings.kagariKeepHomeTabs(edited)
            settings.kagariEditDecks { kagariSwitchDeck(second) }
            settings.kagariEditDecks()
            assertEquals(listOf("c"), settings.columns())
            settings.kagariEditDecks { kagariSwitchDeck(KAGARI_FIRST_DECK_ID) }
            assertEquals(listOf("a"), settings.columns())
        }
}
