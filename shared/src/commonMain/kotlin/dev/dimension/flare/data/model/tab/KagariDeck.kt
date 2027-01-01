package dev.dimension.flare.data.model.tab

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Immutable
@Serializable
internal data class KagariDeck(
    val id: String,
    val name: String = "",
    val slots: List<TimelineSlot> = emptyList(),
)

internal const val KAGARI_FIRST_DECK_ID: String = "kagari-deck-first"

internal fun TabSettingsV2.kagariSyncedDecks(): Pair<List<KagariDeck>, String> {
    val decks = kagariDecks.ifEmpty { listOf(KagariDeck(id = KAGARI_FIRST_DECK_ID)) }
    val activeId = kagariActiveDeckId?.takeIf { id -> decks.any { it.id == id } } ?: decks.first().id
    return decks.map { if (it.id == activeId) it.copy(slots = homeSlots) else it } to activeId
}

internal fun TabSettingsV2.kagariImport(imported: TabSettingsV2): TabSettingsV2 {
    if (imported.kagariDecks.isNotEmpty() || kagariDecks.isEmpty()) return imported
    val (decks, activeId) = kagariSyncedDecks()
    return imported.copy(
        kagariDecks = decks.map { if (it.id == activeId) it.copy(slots = imported.homeSlots) else it },
        kagariActiveDeckId = activeId,
    )
}

internal fun TabSettingsV2.kagariSwitchDeck(id: String): TabSettingsV2 {
    val (decks, activeId) = kagariSyncedDecks()
    if (id == activeId) return this
    val target = decks.firstOrNull { it.id == id } ?: return this
    return copy(homeSlots = target.slots, kagariDecks = decks, kagariActiveDeckId = target.id)
}

internal fun TabSettingsV2.kagariAddDeck(name: String): TabSettingsV2 {
    val (decks, _) = kagariSyncedDecks()
    val deck = KagariDeck(id = Uuid.random().toString(), name = name.trim(), slots = homeSlots)
    return copy(kagariDecks = decks + deck, kagariActiveDeckId = deck.id)
}

internal fun TabSettingsV2.kagariRenameDeck(
    id: String,
    name: String,
): TabSettingsV2 {
    val (decks, activeId) = kagariSyncedDecks()
    if (decks.none { it.id == id }) return this
    return copy(
        kagariDecks = decks.map { if (it.id == id) it.copy(name = name.trim()) else it },
        kagariActiveDeckId = activeId,
    )
}

internal fun TabSettingsV2.kagariRemoveDeck(id: String): TabSettingsV2 {
    val (decks, activeId) = kagariSyncedDecks()
    val remaining = decks.filterNot { it.id == id }
    if (remaining.size == decks.size || remaining.isEmpty()) return this
    if (id != activeId) return copy(kagariDecks = remaining, kagariActiveDeckId = activeId)
    val next = remaining.first()
    return copy(homeSlots = next.slots, kagariDecks = remaining, kagariActiveDeckId = next.id)
}

internal fun TabSettingsV2.kagariMapDeckSlots(transform: (List<TimelineSlot>) -> List<TimelineSlot>): List<KagariDeck> =
    kagariDecks.map { it.copy(slots = transform(it.slots)) }
