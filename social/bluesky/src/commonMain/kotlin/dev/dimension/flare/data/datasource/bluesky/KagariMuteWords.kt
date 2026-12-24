package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.MutedWord
import app.bsky.actor.MutedWordActorTarget
import app.bsky.actor.MutedWordTarget
import app.bsky.actor.MutedWordsPref
import app.bsky.actor.PreferencesUnion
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
    val removedIds = remove.mapNotNull { it.id }.toSet()
    val removedValues = remove.filter { it.id == null }.map { it.value }.toSet()
    return kagariEditPreferences(
        accountKey,
        edit = { preferences ->
            val kept =
                preferences
                    .filterIsInstance<PreferencesUnion.MutedWordsPref>()
                    .flatMap { it.value.items }
                    .filterNot { word -> if (word.id != null) word.id in removedIds else word.value in removedValues }
            preferences.filterNot { it is PreferencesUnion.MutedWordsPref } +
                PreferencesUnion.MutedWordsPref(MutedWordsPref(items = (kept + add.map { it.toMutedWord() }).toImmutableList()))
        },
        saved = { kagariRememberMuteWords(accountKey, it) },
    )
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
    quote: JsonContent? = null,
    quoteLanguages: List<String> = emptyList(),
    quoteAuthorFollowed: Boolean = false,
): String? {
    if (words.isEmpty()) return null
    val now = Clock.System.now()
    val records =
        listOfNotNull(
            kagariMuteTargets(record, languages, authorFollowed),
            quote?.let { kagariMuteTargets(it, quoteLanguages, quoteAuthorFollowed) },
        )
    for (targets in records) {
        for (target in targets) {
            kagariMatchMuteWordIn(words, target, now)?.let { return it }
        }
    }
    return null
}

private class KagariMuteTarget(
    val text: String,
    val tags: List<String>,
    val languages: List<String>,
    val authorFollowed: Boolean,
)

private fun kagariMuteTargets(
    record: JsonContent,
    languages: List<String>,
    authorFollowed: Boolean,
): List<KagariMuteTarget>? {
    val json = runCatching { record.decodeAs<JsonObject>() }.getOrNull() ?: return null
    val text = (json["text"] as? JsonPrimitive)?.contentOrNull.orEmpty()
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
    return buildList {
        add(KagariMuteTarget(text, tags, languages, authorFollowed))
        val embed = runCatching { json["embed"]?.jsonObject }.getOrNull()
        val media = runCatching { embed?.get("media")?.jsonObject }.getOrNull()
        for (part in listOfNotNull(embed, media)) {
            for (key in listOf("images", "items")) {
                runCatching { part[key]?.jsonArray }.getOrNull()?.forEach { image ->
                    val alt = runCatching { image.jsonObject.kagariString("alt") }.getOrNull()
                    if (!alt.isNullOrBlank()) add(KagariMuteTarget(alt, emptyList(), languages, authorFollowed))
                }
            }
            runCatching { part["external"]?.jsonObject }.getOrNull()?.let { external ->
                val card = "${external.kagariString("title").orEmpty()} ${external.kagariString("description").orEmpty()}"
                if (card.isNotBlank()) add(KagariMuteTarget(card, emptyList(), emptyList(), authorFollowed))
            }
        }
    }
}

private fun kagariMatchMuteWordIn(
    words: List<KagariMuteWord>,
    target: KagariMuteTarget,
    now: Instant,
): String? {
    val text = target.text.lowercase()
    val tags = target.tags
    val exception = target.languages.firstOrNull()?.substringBefore('-')?.lowercase() in kagariSpacelessLanguages
    for (word in words) {
        val muted = word.value.lowercase().removePrefix("#")
        if (muted.isEmpty()) continue
        if (word.expiresAt != null && word.expiresAt < now) continue
        if (word.excludeFollowing && target.authorFollowed) continue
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
