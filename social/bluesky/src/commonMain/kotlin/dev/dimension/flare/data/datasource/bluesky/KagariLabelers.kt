package dev.dimension.flare.data.datasource.bluesky

import app.bsky.labeler.GetServicesQueryParams
import app.bsky.labeler.GetServicesResponseViewUnion
import dev.dimension.flare.common.Locale
import dev.dimension.flare.data.datasource.microblog.KAGARI_BLUESKY_MODERATION_DID
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import sh.christian.ozone.api.Did

@Serializable
public data class KagariLabelDefinition(
    val identifier: String,
    val name: String,
    val description: String,
    val adultOnly: Boolean,
    val defaultVisibility: KagariLabelVisibility,
    val blursContent: Boolean,
    val blursMedia: Boolean,
)

@Serializable
public data class KagariLabeler(
    val did: String,
    val name: String,
    val handle: String,
    val avatar: String?,
    val description: String?,
    val definitions: List<KagariLabelDefinition>,
)

private val kagariLabelers = KagariAccountCache<Map<String, KagariLabeler>>()

internal fun kagariLabelersFor(accountKey: MicroBlogKey): Map<String, KagariLabeler>? = kagariLabelers[accountKey]

internal val kagariLabelersFlow get() = kagariLabelers.flow

internal fun kagariRestoreLabelers(stored: Map<MicroBlogKey, Map<String, KagariLabeler>>) = kagariLabelers.restore(stored)

internal fun kagariAcceptLabelers(accountKey: MicroBlogKey): String? {
    val filters = kagariContentFiltersFor(accountKey) ?: return null
    return (listOf("$KAGARI_BLUESKY_MODERATION_DID;redact") + filters.subscribedLabelers).joinToString(",")
}

internal suspend fun BlueskyService.kagariLoadLabelers(
    accountKey: MicroBlogKey,
    extra: List<String> = emptyList(),
): Map<String, KagariLabeler> {
    val subscribed = kagariContentFiltersFor(accountKey)?.subscribedLabelers.orEmpty()
    val dids = (listOf(KAGARI_BLUESKY_MODERATION_DID) + subscribed + extra).distinct()
    val loaded =
        dids
            .chunked(KAGARI_GET_SERVICES_LIMIT)
            .flatMap { chunk -> kagariFetchLabelers(chunk) }
            .associateBy { it.did }
    val merged = kagariLabelers[accountKey].orEmpty() + loaded
    kagariLabelers.put(accountKey, merged)
    return merged
}

private suspend fun BlueskyService.kagariFetchLabelers(dids: List<String>): List<KagariLabeler> {
    val language =
        Locale.language
            .substringBefore('-')
            .lowercase()
    return getServices(
        GetServicesQueryParams(
            dids = dids.map { Did(it) }.toImmutableList(),
            detailed = true,
        ),
    ).requireSuccess()
        .views
        .mapNotNull { view ->
            val detailed = (view as? GetServicesResponseViewUnion.LabelerViewDetailed)?.value ?: return@mapNotNull null
            val creator = detailed.creator
            KagariLabeler(
                did = creator.did.did,
                name = creator.displayName?.takeIf { it.isNotBlank() } ?: creator.handle.handle,
                handle = creator.handle.handle,
                avatar = creator.avatar?.uri,
                description = creator.description?.takeIf { it.isNotBlank() },
                definitions =
                    detailed.policies.labelValueDefinitions
                        .orEmpty()
                        .filterNot { it.identifier.startsWith("!") }
                        .map { definition ->
                            val strings =
                                definition.locales.firstOrNull { it.lang.tag.substringBefore('-').lowercase() == language }
                                    ?: definition.locales.firstOrNull { it.lang.tag.lowercase().startsWith("en") }
                                    ?: definition.locales.firstOrNull()
                            KagariLabelDefinition(
                                identifier = definition.identifier,
                                name = strings?.name?.takeIf { it.isNotBlank() } ?: definition.identifier,
                                description = strings?.description.orEmpty(),
                                adultOnly = definition.adultOnly == true,
                                defaultVisibility =
                                    when (definition.defaultSetting?.value) {
                                        "hide" -> KagariLabelVisibility.Hide
                                        "ignore" -> KagariLabelVisibility.Show
                                        else -> KagariLabelVisibility.Warn
                                    },
                                blursContent = definition.blurs.value == "content",
                                blursMedia = definition.blurs.value == "media",
                            )
                        },
            )
        }
}

private const val KAGARI_GET_SERVICES_LIMIT = 50
