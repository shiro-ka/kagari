package dev.dimension.flare.data.datasource.bluesky

import dev.dimension.flare.common.encodeJson
import dev.dimension.flare.data.model.appearance.AppearancePatch
import dev.dimension.flare.data.model.appearance.toGlobalAppearance
import dev.dimension.flare.data.platform.BLUESKY_PLATFORM_ID
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.KagariModerationLabel
import dev.dimension.flare.ui.model.KagariModerationSource
import dev.dimension.flare.ui.model.KagariModerationText
import dev.dimension.flare.ui.model.UiTranslatableText
import dev.dimension.flare.ui.model.createSampleStatus
import dev.dimension.flare.ui.model.createSampleUser
import dev.dimension.flare.ui.model.kagariCoversSensitiveMedia
import dev.dimension.flare.ui.render.toUiPlainText
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

class KagariBlueskyJudgeTest {
    private val text =
        KagariModerationSource(
            texts = persistentListOf(KagariModerationText("今日はネコを見た", languages = persistentListOf("ja"))),
        )
    private val porn = persistentListOf(KagariModerationLabel(value = "porn", src = "did:plc:someone"))
    private val adultOff = KagariContentFilters(adultContentEnabled = false, labels = emptyMap())

    private fun word(
        value: String,
        excludeFollowing: Boolean = false,
        expired: Boolean = false,
    ) = KagariMuteWord(
        id = value,
        value = value,
        tagOnly = false,
        excludeFollowing = excludeFollowing,
        expiresAt = if (expired) Clock.System.now() - 1.hours else null,
    )

    private fun judge(
        source: KagariModerationSource,
        words: List<KagariMuteWord> = emptyList(),
        filters: KagariContentFilters? = null,
        isFromMe: Boolean = false,
    ) = kagariJudge(source, isFromMe = isFromMe, words = words, filters = filters, labelers = null)

    @Test
    fun mutedWordFollowsTheCurrentWords() {
        assertNull(judge(text).mutedWord)
        assertEquals("ネコ", judge(text, words = listOf(word("ネコ"))).mutedWord)
    }

    @Test
    fun mutedWordSkipsOwnPostsExpiredWordsAndFollowedAuthors() {
        assertNull(judge(text, words = listOf(word("ネコ")), isFromMe = true).mutedWord)
        assertNull(judge(text, words = listOf(word("ネコ", expired = true))).mutedWord)
        val followed =
            KagariModerationSource(
                texts =
                    persistentListOf(
                        KagariModerationText("今日はネコを見た", languages = persistentListOf("ja"), authorFollowed = true),
                    ),
            )
        assertNull(
            judge(followed, words = listOf(word("ネコ", excludeFollowing = true)))
                .mutedWord,
        )
    }

    @Test
    fun labelsFollowTheCurrentFilters() {
        val source = KagariModerationSource(labels = porn)
        val before = judge(source)
        assertNull(before.hiddenLabel)
        assertTrue(before.sensitive)
        val after = judge(source, filters = adultOff)
        assertEquals("porn", after.hiddenLabel)
        assertNull(judge(source, filters = adultOff, isFromMe = true).hiddenLabel)
    }

    @Test
    fun embeddedPostsFoldHiddenLabelsIntoTheMediaCover() {
        val source = KagariModerationSource(labels = porn, texts = text.texts, embedded = true)
        val judged = judge(source, words = listOf(word("ネコ")), filters = adultOff)
        assertNull(judged.hiddenLabel)
        assertNull(judged.mutedWord)
        assertEquals("porn", judged.mediaLabel)
        assertTrue(judged.sensitive)
        assertTrue(judged.labelSensitive)
    }

    @Test
    fun onlyWarnedLabelsMayBeShownWithoutACover() {
        val warned = KagariContentFilters(adultContentEnabled = true, labels = mapOf(KagariContentLabel.Porn to KagariLabelVisibility.Warn))
        val hidden = KagariContentFilters(adultContentEnabled = true, labels = mapOf(KagariContentLabel.Porn to KagariLabelVisibility.Hide))
        for (embedded in listOf(false, true)) {
            val source = KagariModerationSource(labels = porn, embedded = embedded)
            assertTrue(judge(source, filters = warned).labelWarnOnly)
            assertFalse(judge(source, filters = hidden).labelWarnOnly)
            assertFalse(judge(source, filters = adultOff).labelWarnOnly)
            assertFalse(judge(source, filters = hidden, isFromMe = true).labelWarnOnly)
            assertFalse(judge(source, filters = null).labelWarnOnly)
            val moderated = porn.adding(KagariModerationLabel(value = "!warn", src = "did:plc:someone"))
            assertFalse(judge(source.copy(labels = moderated), filters = warned).labelWarnOnly)
        }
    }

    @Test
    fun updatingKeepsLabeledMediaCoveredUntilTheUserChooses() {
        fun covered(
            filters: KagariContentFilters,
            showSensitiveContent: Boolean,
            showWarnedLabels: Boolean,
        ) = post(KagariModerationSource(labels = porn))
            .kagariWith(judge(KagariModerationSource(labels = porn), filters = filters))
            .kagariCoversSensitiveMedia(showSensitiveContent, showWarnedLabels)

        val warned = KagariContentFilters(adultContentEnabled = true, labels = mapOf(KagariContentLabel.Porn to KagariLabelVisibility.Warn))
        assertTrue(covered(warned, showSensitiveContent = true, showWarnedLabels = false))
        assertFalse(covered(warned, showSensitiveContent = true, showWarnedLabels = true))
        assertTrue(covered(warned, showSensitiveContent = false, showWarnedLabels = true))
        assertTrue(covered(adultOff, showSensitiveContent = true, showWarnedLabels = true))
        assertFalse(AppearancePatch.EMPTY.toGlobalAppearance().kagariShowWarnedLabels)
    }

    private val me = MicroBlogKey("did:plc:judge-test", "bsky.social")
    private val spam = persistentListOf(KagariModerationLabel(value = "spammy", src = "did:plc:labeler"))
    private val subscribed =
        KagariContentFilters(adultContentEnabled = true, labels = emptyMap(), subscribedLabelers = listOf("did:plc:labeler"))
    private val labeler =
        KagariLabeler(
            did = "did:plc:labeler",
            name = "Labeler",
            handle = "labeler.test",
            avatar = null,
            description = null,
            definitions =
                listOf(
                    KagariLabelDefinition(
                        identifier = "spammy",
                        name = "Spammy",
                        description = "",
                        adultOnly = false,
                        defaultVisibility = KagariLabelVisibility.Hide,
                        blursContent = true,
                        blursMedia = false,
                    ),
                ),
        )

    private fun post(source: KagariModerationSource?) =
        createSampleStatus(createSampleUser()).copy(
            platformId = BLUESKY_PLATFORM_ID,
            accountType = AccountType.Specific(me),
            sourceLanguages = persistentListOf("ja"),
            content = UiTranslatableText("今日はネコを見た".toUiPlainText()),
            sensitive = false,
            kagariModeration = source,
        )

    @Test
    fun savedJudgementStaysUntilTheSettingsArrive() =
        runTest {
            val saved = post(text.copy(labels = porn)).copy(kagariMutedWord = "ネコ", kagariHiddenLabel = "porn")
            val shown = kagariBlueskyPostJudge.first().judge(saved)
            assertEquals("ネコ", shown.kagariMutedWord)
            assertEquals("porn", shown.kagariHiddenLabel)
        }

    @Test
    fun partlyLoadedSettingsNeverLoosenTheSavedLabels() {
        val saved = post(KagariModerationSource(labels = spam)).copy(kagariHiddenLabel = "Spammy")

        fun shown(settings: KagariModerationSettings) = kagariPostJudge(mapOf(me to settings)).judge(saved)
        assertEquals("Spammy", shown(KagariModerationSettings(words = emptyList())).kagariHiddenLabel)
        assertEquals("Spammy", shown(KagariModerationSettings(filters = subscribed)).kagariHiddenLabel)
        val loaded = KagariModerationSettings(filters = subscribed, labelers = mapOf(labeler.did to labeler))
        assertEquals("Spammy", shown(loaded).kagariHiddenLabel)
        val shownByUser = subscribed.copy(labelerLabels = mapOf(labeler.did to mapOf("spammy" to KagariLabelVisibility.Show)))
        assertNull(shown(loaded.copy(filters = shownByUser)).kagariHiddenLabel)
        assertNull(shown(loaded.copy(filters = subscribed.copy(subscribedLabelers = emptyList()))).kagariHiddenLabel)
    }

    @Test
    fun postsSavedWithoutTheirSourceFollowNewWords() {
        fun shown(vararg words: KagariMuteWord) =
            kagariPostJudge(mapOf(me to KagariModerationSettings(words = words.toList()))).judge(post(null)).kagariMutedWord
        assertEquals("ネコ", shown(word("ネコ")))
        assertNull(shown(word("イヌ")))
    }

    @Test
    fun settingsSurviveBeingSaved() {
        val settings =
            KagariModerationSettings(
                words = listOf(word("ネコ", expired = true)),
                filters = subscribed.copy(labels = mapOf(KagariContentLabel.Porn to KagariLabelVisibility.Warn)),
                labelers = mapOf(labeler.did to labeler),
            )
        assertEquals(mapOf(me to settings), kagariDecodeModeration(mapOf(me.toString() to settings.encodeJson())))
        assertEquals(emptyMap(), kagariDecodeModeration(mapOf(me.toString() to "broken")))
    }
}
