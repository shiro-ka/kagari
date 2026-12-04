package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.MutedWord
import app.bsky.actor.MutedWordActorTarget
import app.bsky.actor.MutedWordTarget
import app.bsky.actor.MutedWordsPref
import app.bsky.actor.PreferencesUnion
import app.bsky.actor.PutPreferencesRequest
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import sh.christian.ozone.api.model.JsonContent
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

public data class KagariMuteWord(
    val id: String?,
    val value: String,
    val tagOnly: Boolean,
    val excludeFollowing: Boolean,
    val expiresAt: Instant?,
)

private val kagariMuteWords = KagariAccountCache<List<KagariMuteWord>>()

internal fun kagariMuteWordsFor(accountKey: MicroBlogKey): List<KagariMuteWord> = kagariMuteWords[accountKey].orEmpty()

internal suspend fun BlueskyService.kagariLoadMuteWords(accountKey: MicroBlogKey): List<KagariMuteWord> =
    kagariRememberMuteWords(accountKey, getPreferences().requireResponse().preferences)

internal fun kagariRememberMuteWords(
    accountKey: MicroBlogKey,
    preferences: List<PreferencesUnion>,
): List<KagariMuteWord> {
    val words =
        preferences
            .filterIsInstance<PreferencesUnion.MutedWordsPref>()
            .flatMap { it.value.items }
            .map { word ->
                KagariMuteWord(
                    id = word.id,
                    value = word.value,
                    tagOnly = word.targets.none { it is MutedWordTarget.Content },
                    excludeFollowing = word.actorTarget is MutedWordActorTarget.ExcludeFollowing,
                    expiresAt = word.expiresAt,
                )
            }
    kagariMuteWords.put(accountKey, words)
    return words
}

internal suspend fun BlueskyService.kagariUpdateMuteWords(
    accountKey: MicroBlogKey,
    add: List<KagariMuteWord> = emptyList(),
    remove: List<KagariMuteWord> = emptyList(),
): List<KagariMuteWord> {
    val preferences = getPreferences().requireResponse().preferences
    val removedIds = remove.mapNotNull { it.id }.toSet()
    val removedValues = remove.filter { it.id == null }.map { it.value }.toSet()
    val kept =
        preferences
            .filterIsInstance<PreferencesUnion.MutedWordsPref>()
            .flatMap { it.value.items }
            .filterNot { word -> if (word.id != null) word.id in removedIds else word.value in removedValues }
    val next =
        preferences.filterNot { it is PreferencesUnion.MutedWordsPref } +
            PreferencesUnion.MutedWordsPref(MutedWordsPref(items = (kept + add.map { it.toMutedWord() }).toImmutableList()))
    putPreferences(PutPreferencesRequest(preferences = next.toImmutableList()))
    return kagariRememberMuteWords(accountKey, next)
}

private fun KagariMuteWord.toMutedWord(): MutedWord =
    MutedWord(
        id = id ?: Uuid.random().toString(),
        value = value,
        targets =
            if (tagOnly) {
                listOf<MutedWordTarget>(MutedWordTarget.Tag).toImmutableList()
            } else {
                listOf(MutedWordTarget.Content, MutedWordTarget.Tag).toImmutableList()
            },
        actorTarget = if (excludeFollowing) MutedWordActorTarget.ExcludeFollowing else MutedWordActorTarget.All,
        expiresAt = expiresAt,
    )

private val kagariSpacelessLanguages = setOf("ja", "zh", "ko", "th", "vi")
private val kagariWordBoundary = Regex("[\\s]+")
private val kagariEdgePunctuation = Regex("(?:^\\p{P}+|\\p{P}+$)")
private val kagariPunctuation = Regex("\\p{P}+")
private val kagariSpaceOrPunctuation = Regex("(?:\\s|\\p{P})+?")

internal fun kagariMatchMuteWord(
    words: List<KagariMuteWord>,
    record: JsonContent,
    languages: List<String>,
    authorFollowed: Boolean,
): String? {
    if (words.isEmpty()) return null
    val json = runCatching { record.decodeAs<JsonObject>() }.getOrNull() ?: return null
    val text = (json["text"] as? JsonPrimitive)?.contentOrNull.orEmpty().lowercase()
    val tags =
        buildList {
            runCatching { json["tags"]?.jsonArray }.getOrNull()?.forEach { tag ->
                (tag as? JsonPrimitive)?.contentOrNull?.let { add(it.lowercase()) }
            }
            runCatching { json["facets"]?.jsonArray }.getOrNull()?.forEach { facet ->
                runCatching { facet.jsonObject["features"]?.jsonArray }.getOrNull()?.forEach { feature ->
                    val obj = runCatching { feature.jsonObject }.getOrNull() ?: return@forEach
                    if (obj.kagariString("\$type") == "app.bsky.richtext.facet#tag") {
                        obj.kagariString("tag")?.let { add(it.lowercase()) }
                    }
                }
            }
        }
    val exception = languages.firstOrNull()?.substringBefore('-')?.lowercase() in kagariSpacelessLanguages
    val now = Clock.System.now()
    for (word in words) {
        val muted = word.value.lowercase().removePrefix("#")
        if (muted.isEmpty()) continue
        if (word.expiresAt != null && word.expiresAt < now) continue
        if (word.excludeFollowing && authorFollowed) continue
        if (muted in tags) return word.value
        if (word.tagOnly) continue
        if ((muted.length == 1 || exception) && text.contains(muted)) return word.value
        if (muted.length > text.length) continue
        if (muted == text) return word.value
        if (kagariSpaceOrPunctuation.containsMatchIn(muted) && text.contains(muted)) return word.value
        for (candidate in text.split(kagariWordBoundary)) {
            if (candidate == muted) return word.value
            val trimmed = candidate.replace(kagariEdgePunctuation, "")
            if (trimmed == muted) return word.value
            if (muted.length > trimmed.length) continue
            if (kagariPunctuation.containsMatchIn(trimmed)) {
                if (trimmed.contains('/')) break
                val spaced = trimmed.replace(kagariPunctuation, " ")
                if (spaced == muted) return word.value
                if (spaced.replace(" ", "") == muted) return word.value
                if (trimmed.split(kagariPunctuation).any { it == muted }) return word.value
            }
        }
    }
    return null
}
