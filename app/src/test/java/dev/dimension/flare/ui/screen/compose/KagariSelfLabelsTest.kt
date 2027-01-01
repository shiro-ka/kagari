package dev.dimension.flare.ui.screen.compose

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KagariSelfLabelsTest {
    private fun post(
        text: String,
        hasMedia: Boolean = false,
        noLinkCard: Boolean = false,
    ) = KagariLabelTarget(text, hasMedia, noLinkCard)

    @Test
    fun linkCardInAnotherThreadPostKeepsTheLabels() {
        val thread = listOf(post("look https://example.com"), post("second"))
        assertFalse(kagariHasLinkCard(thread[1].text, false, null))
        assertTrue(kagariSelfLabelsApply(thread, null, firstHasEmbed = false))
    }

    @Test
    fun mediaInAnotherThreadPostKeepsTheLabels() {
        assertTrue(kagariSelfLabelsApply(listOf(post("first"), post("second", hasMedia = true)), null, false))
    }

    @Test
    fun textOnlyThreadDropsTheLabels() {
        assertFalse(kagariSelfLabelsApply(listOf(post("first"), post("second")), null, false))
    }

    @Test
    fun dismissedLinkCardDropsTheLabels() {
        assertFalse(kagariSelfLabelsApply(listOf(post("https://example.com", noLinkCard = true), post("second")), null, false))
    }

    @Test
    fun embedOnTheFirstPostOnlyBlocksItsOwnLinkCard() {
        assertFalse(kagariSelfLabelsApply(listOf(post("https://example.com"), post("second")), null, true))
        assertTrue(kagariSelfLabelsApply(listOf(post("first"), post("https://example.com")), null, true))
    }
}
