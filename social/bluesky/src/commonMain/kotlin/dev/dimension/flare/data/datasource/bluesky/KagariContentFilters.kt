package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.AdultContentPref
import app.bsky.actor.ContentLabelPref
import app.bsky.actor.ContentLabelPrefVisibility
import app.bsky.actor.LabelerPrefItem
import app.bsky.actor.LabelersPref
import app.bsky.actor.PreferencesUnion
import com.atproto.label.Label
import dev.dimension.flare.data.datasource.microblog.KAGARI_BLUESKY_MODERATION_DID
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.KagariModerationLabel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import sh.christian.ozone.api.Did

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

@Serializable
public data class KagariContentFilters(
    val adultContentEnabled: Boolean,
    val labels: Map<KagariContentLabel, KagariLabelVisibility>,
    val subscribedLabelers: List<String> = emptyList(),
    val labelerLabels: Map<String, Map<String, KagariLabelVisibility>> = emptyMap(),
) {
    public fun visibility(label: KagariContentLabel): KagariLabelVisibility =
        if (label.adultOnly && !adultContentEnabled) {
            KagariLabelVisibility.Hide
        } else {
            labels[label] ?: label.defaultVisibility
        }

    public fun visibility(
        labelerDid: String,
        definition: KagariLabelDefinition,
    ): KagariLabelVisibility =
        if (definition.adultOnly && !adultContentEnabled) {
            KagariLabelVisibility.Hide
        } else {
            labelerLabels[labelerDid]?.get(definition.identifier) ?: definition.defaultVisibility
        }

    public fun isSubscribed(labelerDid: String): Boolean =
        labelerDid == KAGARI_BLUESKY_MODERATION_DID || labelerDid in subscribedLabelers
}

internal data class KagariLabelDecision(
    val hiddenLabel: String? = null,
    val hiddenLabelBy: String? = null,
    val warnLabel: String? = null,
    val warnLabelBy: String? = null,
    val mediaLabel: String? = null,
    val mediaLabelBy: String? = null,
    val sensitive: Boolean = false,
    val sensitiveByLabelSettings: Boolean = false,
    val warnOnly: Boolean = false,
    val badges: List<String> = emptyList(),
)

private data class KagariLabelHit(
    val name: String,
    val by: String?,
    val visibility: KagariLabelVisibility,
    val blursContent: Boolean,
    val blursMedia: Boolean,
)

private val kagariContentFilters = KagariAccountCache<KagariContentFilters>()

internal fun kagariContentFiltersFor(accountKey: MicroBlogKey): KagariContentFilters? = kagariContentFilters[accountKey]

internal val kagariContentFiltersFlow get() = kagariContentFilters.flow

internal fun kagariRestoreContentFilters(stored: Map<MicroBlogKey, KagariContentFilters>) = kagariContentFilters.restore(stored)

internal fun List<Label>.kagariModerationLabels(): List<KagariModerationLabel> =
    filterNot { it.neg == true }.map { KagariModerationLabel(value = it.`val`, src = it.src.did) }

internal fun kagariDecideLabels(
    filters: KagariContentFilters?,
    labelerMap: Map<String, KagariLabeler>?,
    active: List<KagariModerationLabel>,
    isFromMe: Boolean,
): KagariLabelDecision {
    if (active.isEmpty()) {
        return KagariLabelDecision()
    }
    if (filters == null) {
        val values = active.map { it.value }.toSet()
        val moderated = "!warn" in values || "!hide" in values
        return KagariLabelDecision(
            sensitive = moderated || KagariContentLabel.entries.any { it.value in values },
            sensitiveByLabelSettings = moderated,
        )
    }
    val labelers = labelerMap.orEmpty()
    val hits =
        active.mapNotNull { label ->
            val value = label.value
            val src = label.src
            val by = labelers[src]?.name
            val known = KagariContentLabel.entries.firstOrNull { it.value == value }
            when {
                value == "!hide" -> KagariLabelHit(value, by, KagariLabelVisibility.Hide, blursContent = true, blursMedia = false)
                value == "!warn" -> KagariLabelHit(value, by, KagariLabelVisibility.Warn, blursContent = true, blursMedia = false)
                known != null -> KagariLabelHit(value, by, filters.visibility(known), blursContent = false, blursMedia = true)
                !filters.isSubscribed(src) -> null
                else ->
                    labelers[src]?.definitions?.firstOrNull { it.identifier == value }?.let { definition ->
                        KagariLabelHit(
                            name = definition.name,
                            by = by,
                            visibility = filters.visibility(src, definition),
                            blursContent = definition.blursContent,
                            blursMedia = definition.blursMedia,
                        )
                    }
            }
        }
    val hidden = if (isFromMe) null else hits.firstOrNull { it.visibility == KagariLabelVisibility.Hide }
    val warn =
        hits.firstOrNull {
            it.blursContent &&
                (it.visibility == KagariLabelVisibility.Warn || (isFromMe && it.visibility == KagariLabelVisibility.Hide))
        }
    val media = hits.firstOrNull { it.blursMedia && it.visibility != KagariLabelVisibility.Show }
    val covering = hits.filter { (it.blursMedia || it.blursContent) && it.visibility != KagariLabelVisibility.Show }
    return KagariLabelDecision(
        hiddenLabel = hidden?.name,
        hiddenLabelBy = hidden?.by,
        warnLabel = warn?.name,
        warnLabelBy = warn?.by,
        mediaLabel = media?.name,
        mediaLabelBy = media?.by,
        sensitive = media != null,
        sensitiveByLabelSettings = media != null,
        warnOnly = covering.isNotEmpty() && covering.all { it.visibility == KagariLabelVisibility.Warn && !it.name.startsWith("!") },
        badges =
            hits
                .filter { !it.blursContent && !it.blursMedia && it.visibility == KagariLabelVisibility.Warn }
                .map { hit -> hit.by?.takeIf { it.isNotBlank() }?.let { "${hit.name} · $it" } ?: hit.name }
                .distinct(),
    )
}

internal suspend fun BlueskyService.kagariLoadContentFilters(accountKey: MicroBlogKey): KagariContentFilters =
    kagariRememberContentFilters(accountKey, getPreferences().requireSuccess().preferences)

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
    val contentLabelPrefs =
        preferences
            .filterIsInstance<PreferencesUnion.ContentLabelPref>()
            .map { it.value }
    val labels =
        contentLabelPrefs
            .filter { it.labelerDid == null }
            .mapNotNull { pref ->
                val label = KagariContentLabel.entries.firstOrNull { it.value == pref.label } ?: return@mapNotNull null
                val visibility = pref.visibility.toKagari() ?: return@mapNotNull null
                label to visibility
            }.toMap()
    val labelerLabels =
        contentLabelPrefs
            .mapNotNull { pref ->
                val did = pref.labelerDid?.did ?: return@mapNotNull null
                val visibility = pref.visibility.toKagari() ?: return@mapNotNull null
                Triple(did, pref.label, visibility)
            }.groupBy({ it.first }, { it.second to it.third })
            .mapValues { (_, entries) -> entries.toMap() }
    val subscribed =
        preferences
            .filterIsInstance<PreferencesUnion.LabelersPref>()
            .flatMap { pref -> pref.value.labelers.map { it.did.did } }
            .filterNot { it == KAGARI_BLUESKY_MODERATION_DID }
            .distinct()
    val filters =
        KagariContentFilters(
            adultContentEnabled = adult,
            labels = labels,
            subscribedLabelers = subscribed,
            labelerLabels = labelerLabels,
        )
    kagariContentFilters.put(accountKey, filters)
    return filters
}

internal sealed interface KagariContentFiltersChange {
    data class Adult(
        val enabled: Boolean,
    ) : KagariContentFiltersChange

    data class GlobalLabel(
        val label: KagariContentLabel,
        val visibility: KagariLabelVisibility,
    ) : KagariContentFiltersChange

    data class LabelerLabel(
        val labelerDid: String,
        val identifier: String,
        val visibility: KagariLabelVisibility,
    ) : KagariContentFiltersChange

    data class Subscription(
        val labelerDid: String,
        val subscribed: Boolean,
    ) : KagariContentFiltersChange
}

internal suspend fun BlueskyService.kagariUpdateContentFilters(
    accountKey: MicroBlogKey,
    change: KagariContentFiltersChange,
): KagariContentFilters =
    kagariEditPreferences(
        accountKey,
        edit = { kagariApplyChange(it, change) },
        saved = { kagariRememberContentFilters(accountKey, it) },
    )

private fun kagariApplyChange(
    preferences: List<PreferencesUnion>,
    change: KagariContentFiltersChange,
): List<PreferencesUnion> =
    when (change) {
        is KagariContentFiltersChange.Adult ->
            preferences.filterNot { it is PreferencesUnion.AdultContentPref } +
                PreferencesUnion.AdultContentPref(AdultContentPref(enabled = change.enabled))

        is KagariContentFiltersChange.GlobalLabel ->
            preferences.filterNot {
                it is PreferencesUnion.ContentLabelPref && it.value.labelerDid == null && it.value.label == change.label.value
            } +
                PreferencesUnion.ContentLabelPref(
                    ContentLabelPref(label = change.label.value, visibility = change.visibility.toPref()),
                )

        is KagariContentFiltersChange.LabelerLabel ->
            preferences.filterNot {
                it is PreferencesUnion.ContentLabelPref &&
                    it.value.labelerDid?.did == change.labelerDid &&
                    it.value.label == change.identifier
            } +
                PreferencesUnion.ContentLabelPref(
                    ContentLabelPref(
                        labelerDid = Did(change.labelerDid),
                        label = change.identifier,
                        visibility = change.visibility.toPref(),
                    ),
                )

        is KagariContentFiltersChange.Subscription -> {
            val current =
                preferences
                    .filterIsInstance<PreferencesUnion.LabelersPref>()
                    .flatMap { pref -> pref.value.labelers }
                    .filterNot { it.did.did == change.labelerDid }
            val labelers =
                if (change.subscribed) {
                    current + LabelerPrefItem(did = Did(change.labelerDid))
                } else {
                    current
                }
            preferences.filterNot { it is PreferencesUnion.LabelersPref } +
                PreferencesUnion.LabelersPref(LabelersPref(labelers = labelers.toImmutableList()))
        }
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
