package dev.dimension.flare.data.datasource.bluesky

import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.KagariModerationSource
import dev.dimension.flare.ui.model.KagariPostJudge
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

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
    combine(kagariMuteWordsFlow, kagariContentFiltersFlow, kagariLabelersFlow) { words, filters, labelers ->
        KagariPostJudge { post ->
            val source = post.kagariModeration
            val accountKey = (post.accountType as? AccountType.Specific)?.accountKey
            if (source == null || accountKey == null) {
                post
            } else {
                post.kagariWith(
                    kagariJudge(
                        source = source,
                        isFromMe = post.user?.key == accountKey,
                        words = words[accountKey].orEmpty(),
                        filters = filters[accountKey],
                        labelers = labelers[accountKey],
                    ),
                )
            }
        }
    }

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
        kagariLabelBadges = judgement.badges.toPersistentList(),
    )
}
