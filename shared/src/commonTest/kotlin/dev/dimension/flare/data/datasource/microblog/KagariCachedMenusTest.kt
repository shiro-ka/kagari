package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.collections.immutable.toPersistentList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class KagariCachedMenusTest {
    private val accountKey = MicroBlogKey("me", "bsky.social")
    private val accountType = AccountType.Specific(accountKey)
    private val first = MicroBlogKey("at://me/app.bsky.feed.post/1", "bsky.social")
    private val second = MicroBlogKey("at://me/app.bsky.feed.post/2", "bsky.social")

    private fun pinMenu(
        statusKey: MicroBlogKey,
        vararg pins: Boolean,
    ): List<ActionMenu> =
        listOf(
            ActionMenu.Divider,
            ActionMenu.Group(
                displayItem = ActionMenu.Item(text = ActionMenu.Item.Text.Raw("more")),
                actions = pins.map { kagariPinPostItem(statusKey, accountType, it) }.toPersistentList(),
            ),
            ActionMenu.Divider,
        )

    @Test
    fun thePinMenuLinkCarriesTheRouteName() {
        assertNotNull(kagariPinMenuNeedle(kagariPinPostItem(first, accountType, pin = true)))
        assertNotNull(kagariPinMenuNeedle(kagariPinPostItem(second, accountType, pin = false)))
    }

    @Test
    fun pinningAPostTurnsItsItemIntoUnpin() {
        assertEquals(pinMenu(first, false), pinMenu(first, true).kagariWithPinned(first, pinned = true))
    }

    @Test
    fun pinningAnotherPostTurnsTheOldUnpinBackIntoPin() {
        assertEquals(pinMenu(first, true), pinMenu(first, false).kagariWithPinned(second, pinned = true))
    }

    @Test
    fun unpinningLeavesOtherPostsAlone() {
        assertEquals(pinMenu(second, false), pinMenu(second, false).kagariWithPinned(first, pinned = false))
        assertEquals(pinMenu(first, true), pinMenu(first, false).kagariWithPinned(first, pinned = false))
    }

    @Test
    fun anUnknownStateCollapsesIntoTheOneThatFits() {
        assertEquals(pinMenu(first, false), pinMenu(first, true, false).kagariWithPinned(first, pinned = true))
        assertEquals(pinMenu(second, true), pinMenu(second, true, false).kagariWithPinned(first, pinned = true))
    }

    @Test
    fun mutingAThreadFlipsEveryPostInThatThreadOnly() {
        val root = first.id
        val inThread: List<ActionMenu> = listOf(kagariMuteThreadItem(second, accountType, root, mute = true))
        val elsewhere: List<ActionMenu> = listOf(kagariMuteThreadItem(second, accountType, "at://me/app.bsky.feed.post/9", mute = true))

        assertEquals(
            listOf<ActionMenu>(kagariMuteThreadItem(second, accountType, root, mute = false)),
            inThread.kagariWithThreadMuted(root, muted = true),
        )
        assertEquals(elsewhere, elsewhere.kagariWithThreadMuted(root, muted = true))
        assertEquals(inThread, inThread.kagariWithThreadMuted(root, muted = true).kagariWithThreadMuted(root, muted = false))
    }
}
