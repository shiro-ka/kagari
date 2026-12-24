package dev.dimension.flare.data.model.tab

import dev.dimension.flare.common.JSON
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoBuf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
class KagariDeckTest {
    @Serializable
    private data class OldTabSettings(
        val homeSlots: List<TimelineSlot> = emptyList(),
    )

    private fun slot(id: String) = TimelineSlot(id = id, content = TimelineSlotContent.Group())

    @Test
    fun settingsSavedBeforeDecksAreReadAsOneDeck() {
        val bytes = ProtoBuf.encodeToByteArray(OldTabSettings.serializer(), OldTabSettings(listOf(slot("a"), slot("b"))))
        val settings = ProtoBuf.decodeFromByteArray(TabSettingsV2.serializer(), bytes)
        assertEquals(listOf("a", "b"), settings.homeSlots.map { it.id })
        assertTrue(settings.kagariDecks.isEmpty())
        assertNull(settings.kagariActiveDeckId)
        val (decks, activeId) = settings.kagariSyncedDecks()
        assertEquals(listOf(KAGARI_FIRST_DECK_ID), decks.map { it.id })
        assertEquals(KAGARI_FIRST_DECK_ID, activeId)
    }

    @Test
    fun exportsWithoutDecksAreStillRead() {
        val settings = JSON.decodeFromString(TabSettingsV2.serializer(), "{\"homeSlots\":[]}")
        assertTrue(settings.kagariDecks.isEmpty())
    }

    @Test
    fun decksSurviveTheStoreRoundTrip() {
        val settings = TabSettingsV2(homeSlots = listOf(slot("a"))).kagariAddDeck("work")
        val bytes = ProtoBuf.encodeToByteArray(TabSettingsV2.serializer(), settings)
        assertEquals(settings, ProtoBuf.decodeFromByteArray(TabSettingsV2.serializer(), bytes))
    }

    @Test
    fun decksSurviveTheExportRoundTrip() {
        val settings = TabSettingsV2(homeSlots = listOf(slot("a"))).kagariAddDeck("work").copy(homeSlots = listOf(slot("b")))
        val json = JSON.encodeToString(TabSettingsV2.serializer(), settings)
        assertEquals(settings, JSON.decodeFromString(TabSettingsV2.serializer(), json))
    }

    @Test
    fun switchingKeepsEachDecksColumns() {
        val first = TabSettingsV2(homeSlots = listOf(slot("a")))
        val added = first.kagariAddDeck("second").copy(homeSlots = listOf(slot("b"), slot("c")))
        val secondId = added.kagariActiveDeckId!!
        val back = added.kagariSwitchDeck(KAGARI_FIRST_DECK_ID)
        assertEquals(listOf("a"), back.homeSlots.map { it.id })
        val again = back.kagariSwitchDeck(secondId)
        assertEquals(listOf("b", "c"), again.homeSlots.map { it.id })
    }

    @Test
    fun removingTheActiveDeckMovesToTheNextOne() {
        val settings =
            TabSettingsV2(homeSlots = listOf(slot("a")))
                .kagariAddDeck("second")
                .copy(homeSlots = listOf(slot("b")))
        val removed = settings.kagariRemoveDeck(settings.kagariActiveDeckId!!)
        assertEquals(KAGARI_FIRST_DECK_ID, removed.kagariActiveDeckId)
        assertEquals(listOf("a"), removed.homeSlots.map { it.id })
        assertEquals(removed, removed.kagariRemoveDeck(KAGARI_FIRST_DECK_ID))
    }

    @Test
    fun renameKeepsTheColumns() {
        val settings = TabSettingsV2(homeSlots = listOf(slot("a"))).kagariRenameDeck(KAGARI_FIRST_DECK_ID, " main ")
        assertEquals("main", settings.kagariDecks.single().name)
        assertEquals(listOf("a"), settings.kagariDecks.single().slots.map { it.id })
    }

    @Test
    fun importingAFileWithoutDecksKeepsTheDecksAndReplacesTheActiveColumns() {
        val current =
            TabSettingsV2(homeSlots = listOf(slot("a")))
                .kagariAddDeck("second")
                .copy(homeSlots = listOf(slot("b")))
        val imported = current.kagariImport(TabSettingsV2(homeSlots = listOf(slot("c"), slot("d"))))
        assertEquals(listOf("c", "d"), imported.homeSlots.map { it.id })
        assertEquals(current.kagariActiveDeckId, imported.kagariActiveDeckId)
        assertEquals(listOf(listOf("a"), listOf("c", "d")), imported.kagariDecks.map { deck -> deck.slots.map { it.id } })
        assertEquals(listOf("", "second"), imported.kagariDecks.map { it.name })
    }

    @Test
    fun importingAFileWithDecksReplacesThem() {
        val current = TabSettingsV2(homeSlots = listOf(slot("a"))).kagariAddDeck("second")
        val file = TabSettingsV2(homeSlots = listOf(slot("x"))).kagariRenameDeck(KAGARI_FIRST_DECK_ID, "file")
        assertEquals(file, current.kagariImport(file))
    }
}
