package dev.dimension.flare.data.datasource.bluesky

import dev.dimension.flare.common.decodeJson
import dev.dimension.flare.common.encodeJson
import dev.dimension.flare.data.datastore.KagariModerationStore
import dev.dimension.flare.di.koinGet
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

@Serializable
internal data class KagariModerationSettings(
    val words: List<KagariMuteWord>? = null,
    val filters: KagariContentFilters? = null,
    val labelers: Map<String, KagariLabeler>? = null,
)

internal val kagariModerationSettingsFlow: Flow<Map<MicroBlogKey, KagariModerationSettings>> =
    combine(kagariMuteWordsFlow, kagariContentFiltersFlow, kagariLabelersFlow) { words, filters, labelers ->
        (words.keys + filters.keys + labelers.keys).associateWith { key ->
            KagariModerationSettings(words = words[key], filters = filters[key], labelers = labelers[key])
        }
    }

internal fun kagariKnowsModeration(accountKey: MicroBlogKey): Boolean =
    accountKey in kagariMuteWordsFlow.value && accountKey in kagariContentFiltersFlow.value && accountKey in kagariLabelersFlow.value

private val kagariRestoreMutex = Mutex()
private var kagariModerationRestored = false

internal suspend fun kagariRestoreModeration() {
    if (kagariModerationRestored) return
    kagariRestoreMutex.withLock {
        if (kagariModerationRestored) return
        val store = runCatching { koinGet<KagariModerationStore>() }.getOrNull()
        val stored =
            try {
                store?.load()?.let(::kagariDecodeModeration).orEmpty()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                error.printStackTrace()
                emptyMap()
            }
        kagariRestoreMuteWords(stored.kagariValues { it.words })
        kagariRestoreContentFilters(stored.kagariValues { it.filters })
        kagariRestoreLabelers(stored.kagariValues { it.labelers })
        kagariModerationRestored = true
        if (store != null) koinGet<CoroutineScope>().launch { kagariKeepModeration(store, stored) }
    }
}

private suspend fun kagariKeepModeration(
    store: KagariModerationStore,
    stored: Map<MicroBlogKey, KagariModerationSettings>,
) {
    var saved = stored
    kagariModerationSettingsFlow.collect { current ->
        current.forEach { (key, value) ->
            if (saved[key] != value) {
                try {
                    store.save(key, value.encodeJson())
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    error.printStackTrace()
                }
            }
        }
        saved = current
    }
}

internal fun kagariDecodeModeration(stored: Map<String, String>): Map<MicroBlogKey, KagariModerationSettings> =
    stored.entries
        .mapNotNull { (key, value) ->
            runCatching { MicroBlogKey.valueOf(key) to value.decodeJson<KagariModerationSettings>() }.getOrNull()
        }.toMap()

private fun <T : Any> Map<MicroBlogKey, KagariModerationSettings>.kagariValues(
    value: (KagariModerationSettings) -> T?,
): Map<MicroBlogKey, T> = mapNotNull { (key, settings) -> value(settings)?.let { key to it } }.toMap()
