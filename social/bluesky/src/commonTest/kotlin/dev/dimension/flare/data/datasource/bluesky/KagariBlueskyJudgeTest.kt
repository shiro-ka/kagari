package dev.dimension.flare.data.datasource.bluesky

import dev.dimension.flare.ui.model.KagariModerationLabel
import dev.dimension.flare.ui.model.KagariModerationSource
import dev.dimension.flare.ui.model.KagariModerationText
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
