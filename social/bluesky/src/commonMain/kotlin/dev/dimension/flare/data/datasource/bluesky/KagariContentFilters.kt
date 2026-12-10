package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.AdultContentPref
import app.bsky.actor.ContentLabelPref
import app.bsky.actor.ContentLabelPrefVisibility
import app.bsky.actor.PreferencesUnion
import app.bsky.actor.PutPreferencesRequest
import com.atproto.label.Label
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

public enum class KagariLabelVisibility {
    Show,
    Warn,
    Hide,
}

public enum class KagariContentLabel(
    public val value: String,
    public val adultOnly: Boolean,
    internal val defaultVisibility: KagariLabelVisibility,
) {
    Porn("porn", adultOnly = true, defaultVisibility = KagariLabelVisibility.Hide),
    Sexual("sexual", adultOnly = true, defaultVisibility = KagariLabelVisibility.Warn),
    GraphicMedia("graphic-media", adultOnly = true, defaultVisibility = KagariLabelVisibility.Warn),
    Nudity("nudity", adultOnly = false, defaultVisibility = KagariLabelVisibility.Show),
}

public data class KagariContentFilters(
    val adultContentEnabled: Boolean,
    val labels: Map<KagariContentLabel, KagariLabelVisibility>,
) {
    public fun visibility(label: KagariContentLabel): KagariLabelVisibility =
        if (label.adultOnly && !adultContentEnabled) {
            KagariLabelVisibility.Hide
        } else {
            labels[label] ?: label.defaultVisibility
        }
}

internal data class KagariLabelDecision(
    val hiddenLabel: String?,
    val sensitive: Boolean,
    val sensitiveByLabelSettings: Boolean,
)

private val kagariContentFilters = KagariAccountCache<KagariContentFilters>()

private val kagariContentFiltersLock = Mutex()

internal fun kagariContentFiltersFor(accountKey: MicroBlogKey): KagariContentFilters? = kagariContentFilters[accountKey]

internal fun kagariDecideLabels(
    accountKey: MicroBlogKey,
    labels: List<Label>,
    isFromMe: Boolean,
): KagariLabelDecision {
    val values = labels.filterNot { it.neg == true }.map { it.`val` }.toSet()
    if (values.isEmpty()) {
        return KagariLabelDecision(hiddenLabel = null, sensitive = false, sensitiveByLabelSettings = false)
    }
    val moderated = "!warn" in values || "!hide" in values
    val filters = kagariContentFilters[accountKey]
    val known = KagariContentLabel.entries.filter { it.value in values }
    if (filters == null) {
        return KagariLabelDecision(
            hiddenLabel = null,
            sensitive = known.isNotEmpty() || moderated,
            sensitiveByLabelSettings = moderated,
        )
    }
    val visibilities = known.associate { it.value to filters.visibility(it) }
    val hidden =
        when {
            isFromMe -> null
            "!hide" in values -> "!hide"
            else -> visibilities.entries.firstOrNull { it.value == KagariLabelVisibility.Hide }?.key
        }
    val byLabelSettings = moderated || visibilities.values.any { it != KagariLabelVisibility.Show }
    return KagariLabelDecision(
        hiddenLabel = hidden,
        sensitive = byLabelSettings,
        sensitiveByLabelSettings = byLabelSettings,
    )
}

internal suspend fun BlueskyService.kagariLoadContentFilters(accountKey: MicroBlogKey): KagariContentFilters =
    kagariRememberContentFilters(accountKey, getPreferences().requireResponse().preferences)

internal fun kagariRememberContentFilters(
    accountKey: MicroBlogKey,
    preferences: List<PreferencesUnion>,
): KagariContentFilters {
    val adult =
        preferences
            .filterIsInstance<PreferencesUnion.AdultContentPref>()
            .lastOrNull()
            ?.value
            ?.enabled ?: false
    val labels =
        preferences
            .filterIsInstance<PreferencesUnion.ContentLabelPref>()
            .map { it.value }
            .filter { it.labelerDid == null }
            .mapNotNull { pref ->
                val label = KagariContentLabel.entries.firstOrNull { it.value == pref.label } ?: return@mapNotNull null
                val visibility = pref.visibility.toKagari() ?: return@mapNotNull null
                label to visibility
            }.toMap()
    val filters = KagariContentFilters(adultContentEnabled = adult, labels = labels)
    kagariContentFilters.put(accountKey, filters)
    return filters
}

internal suspend fun BlueskyService.kagariUpdateContentFilters(
    accountKey: MicroBlogKey,
    adultContentEnabled: Boolean? = null,
    label: Pair<KagariContentLabel, KagariLabelVisibility>? = null,
): KagariContentFilters =
    kagariContentFiltersLock.withLock {
        kagariWriteContentFilters(accountKey, adultContentEnabled, label)
    }

private suspend fun BlueskyService.kagariWriteContentFilters(
    accountKey: MicroBlogKey,
    adultContentEnabled: Boolean?,
    label: Pair<KagariContentLabel, KagariLabelVisibility>?,
): KagariContentFilters {
    val preferences = getPreferences().requireResponse().preferences
    val next =
        preferences.mapNotNull { pref ->
            when {
                adultContentEnabled != null && pref is PreferencesUnion.AdultContentPref -> null
                label != null && pref is PreferencesUnion.ContentLabelPref &&
                    pref.value.labelerDid == null && pref.value.label == label.first.value -> null
                else -> pref
            }
        } +
            listOfNotNull(
                adultContentEnabled?.let { PreferencesUnion.AdultContentPref(AdultContentPref(enabled = it)) },
                label?.let { (target, visibility) ->
                    PreferencesUnion.ContentLabelPref(
                        ContentLabelPref(label = target.value, visibility = visibility.toPref()),
                    )
                },
            )
    putPreferences(PutPreferencesRequest(preferences = next.toImmutableList()))
    return kagariRememberContentFilters(accountKey, next)
}

private fun ContentLabelPrefVisibility.toKagari(): KagariLabelVisibility? =
    when (this) {
        ContentLabelPrefVisibility.Ignore, ContentLabelPrefVisibility.Show -> KagariLabelVisibility.Show
        ContentLabelPrefVisibility.Warn -> KagariLabelVisibility.Warn
        ContentLabelPrefVisibility.Hide -> KagariLabelVisibility.Hide
        else -> null
    }

private fun KagariLabelVisibility.toPref(): ContentLabelPrefVisibility =
    when (this) {
        KagariLabelVisibility.Show -> ContentLabelPrefVisibility.Ignore
        KagariLabelVisibility.Warn -> ContentLabelPrefVisibility.Warn
        KagariLabelVisibility.Hide -> ContentLabelPrefVisibility.Hide
    }
