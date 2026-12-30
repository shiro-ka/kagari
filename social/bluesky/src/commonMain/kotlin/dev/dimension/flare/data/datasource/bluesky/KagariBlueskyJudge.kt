package dev.dimension.flare.data.datasource.bluesky

import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.KagariModerationSource
import dev.dimension.flare.ui.model.KagariModerationText
import dev.dimension.flare.ui.model.KagariPostJudge
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal data class KagariJudgement(
    val mutedWord: String? = null,
    val hiddenLabel: String? = null,
    val hiddenLabelBy: String? = null,
    val warnLabel: String? = null,
    val warnLabelBy: String? = null,
    val mediaLabel: String? = null,
    val mediaLabelBy: String? = null,
    val sensitive: Boolean = false,
    val labelSensitive: Boolean = false,
    val labelWarnOnly: Boolean = false,
    val badges: List<String> = emptyList(),
)

internal fun kagariJudge(
    source: KagariModerationSource,
    isFromMe: Boolean,
    words: List<KagariMuteWord>,
    filters: KagariContentFilters?,
    labelers: Map<String, KagariLabeler>?,
): KagariJudgement {
    val labels = kagariDecideLabels(filters, labelers, source.labels, isFromMe)
    if (source.embedded) {
        val folded = labels.hiddenLabel != null || labels.warnLabel != null
        return KagariJudgement(
            sensitive = labels.sensitive || folded,
            labelSensitive = labels.sensitiveByLabelSettings || folded,
            labelWarnOnly = labels.warnOnly,
            mediaLabel = labels.hiddenLabel ?: labels.warnLabel ?: labels.mediaLabel,
            mediaLabelBy =
                when {
                    labels.hiddenLabel != null -> labels.hiddenLabelBy
                    labels.warnLabel != null -> labels.warnLabelBy
                    else -> labels.mediaLabelBy
                },
        )
    }
    return KagariJudgement(
        mutedWord = if (isFromMe) null else kagariMatchMuteWord(words, source.texts),
        hiddenLabel = labels.hiddenLabel,
        hiddenLabelBy = labels.hiddenLabelBy,
        warnLabel = labels.warnLabel,
        warnLabelBy = labels.warnLabelBy,
        mediaLabel = labels.mediaLabel,
        mediaLabelBy = labels.mediaLabelBy,
        sensitive = labels.sensitive,
        labelSensitive = labels.sensitiveByLabelSettings,
        labelWarnOnly = labels.warnOnly,
        badges = labels.badges,
    )
}

internal fun kagariJudgeNow(
    accountKey: MicroBlogKey,
    source: KagariModerationSource,
    isFromMe: Boolean,
): KagariJudgement =
    kagariJudge(
        source = source,
        isFromMe = isFromMe,
        words = kagariMuteWordsFor(accountKey),
        filters = kagariContentFiltersFor(accountKey),
        labelers = kagariLabelersFor(accountKey),
    )

internal val kagariBlueskyPostJudge: Flow<KagariPostJudge> =
    flow {
        kagariRestoreModeration()
        emitAll(kagariModerationSettingsFlow.map(::kagariPostJudge))
    }

internal fun kagariPostJudge(settings: Map<MicroBlogKey, KagariModerationSettings>): KagariPostJudge =
    KagariPostJudge { post ->
        val accountKey = (post.accountType as? AccountType.Specific)?.accountKey
        if (accountKey == null) {
            post
        } else {
            post.kagariJudgedWith(settings[accountKey] ?: KagariModerationSettings(), isFromMe = post.user?.key == accountKey)
        }
    }

private fun UiTimelineV2.Post.kagariJudgedWith(
    settings: KagariModerationSettings,
    isFromMe: Boolean,
): UiTimelineV2.Post {
    val source = kagariModeration
    if (source == null) {
        if (isFromMe || kagariMutedWord != null) return this
        val word = kagariMatchMuteWord(settings.words.orEmpty(), listOf(kagariVisibleText())) ?: return this
        return copy(kagariMutedWord = word)
    }
    val judged =
        kagariJudge(
            source = source,
            isFromMe = isFromMe,
            words = settings.words.orEmpty(),
            filters = settings.filters,
            labelers = settings.labelers,
        ).let { if (settings.words == null) it.copy(mutedWord = kagariMutedWord) else it }
    val saved = kagariSavedJudgement(mutedWord = judged.mutedWord)
    val keepSaved = !settings.kagariKnowsLabels(source) && saved.kagariStrictness() > judged.kagariStrictness()
    return kagariWith(if (keepSaved) saved else judged)
}

private fun UiTimelineV2.Post.kagariVisibleText(): KagariModerationText {
    val text = content.original.innerText
    return KagariModerationText(
        text = text,
        tags =
            kagariHashtag
                .findAll(text)
                .map { it.groupValues[1].lowercase() }
                .toList()
                .toPersistentList(),
        languages = sourceLanguages.toPersistentList(),
        authorFollowed = true,
    )
}

private val kagariHashtag = Regex("[#＃]([^\\s#＃]+)")

private fun KagariModerationSettings.kagariKnowsLabels(source: KagariModerationSource): Boolean {
    if (source.labels.isEmpty()) return true
    val filters = filters ?: return false
    return source.labels.none { label ->
        !label.value.startsWith("!") &&
            KagariContentLabel.entries.none { it.value == label.value } &&
            filters.isSubscribed(label.src) &&
            labelers?.containsKey(label.src) != true
    }
}

private fun KagariJudgement.kagariStrictness(): Int =
    when {
        hiddenLabel != null -> 5
        warnLabel != null -> 4
        labelSensitive && !labelWarnOnly -> 3
        labelSensitive -> 2
        sensitive || badges.isNotEmpty() -> 1
        else -> 0
    }

private fun UiTimelineV2.Post.kagariSavedJudgement(mutedWord: String?): KagariJudgement =
    KagariJudgement(
        mutedWord = mutedWord,
        hiddenLabel = kagariHiddenLabel,
        hiddenLabelBy = kagariHiddenLabelBy,
        warnLabel = kagariWarnLabel,
        warnLabelBy = kagariWarnLabelBy,
        mediaLabel = kagariMediaLabel,
        mediaLabelBy = kagariMediaLabelBy,
        sensitive = sensitive,
        labelSensitive = kagariLabelSensitive,
        labelWarnOnly = kagariLabelWarnOnly,
        badges = kagariLabelBadges,
    )

internal fun UiTimelineV2.Post.kagariWith(judgement: KagariJudgement): UiTimelineV2.Post {
    if (
        kagariMutedWord == judgement.mutedWord &&
        kagariHiddenLabel == judgement.hiddenLabel &&
        kagariHiddenLabelBy == judgement.hiddenLabelBy &&
        kagariWarnLabel == judgement.warnLabel &&
        kagariWarnLabelBy == judgement.warnLabelBy &&
        kagariMediaLabel == judgement.mediaLabel &&
        kagariMediaLabelBy == judgement.mediaLabelBy &&
        sensitive == judgement.sensitive &&
        kagariLabelSensitive == judgement.labelSensitive &&
        kagariLabelWarnOnly == judgement.labelWarnOnly &&
        kagariLabelBadges == judgement.badges
    ) {
        return this
    }
    return copy(
        kagariMutedWord = judgement.mutedWord,
        kagariHiddenLabel = judgement.hiddenLabel,
        kagariHiddenLabelBy = judgement.hiddenLabelBy,
        kagariWarnLabel = judgement.warnLabel,
        kagariWarnLabelBy = judgement.warnLabelBy,
        kagariMediaLabel = judgement.mediaLabel,
        kagariMediaLabelBy = judgement.mediaLabelBy,
        sensitive = judgement.sensitive,
        kagariLabelSensitive = judgement.labelSensitive,
        kagariLabelWarnOnly = judgement.labelWarnOnly,
        kagariLabelBadges = judgement.badges.toPersistentList(),
    )
}
