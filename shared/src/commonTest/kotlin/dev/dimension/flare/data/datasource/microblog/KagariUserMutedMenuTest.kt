package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.model.MicroBlogKey
import kotlinx.collections.immutable.toPersistentList
import kotlin.test.Test
import kotlin.test.assertEquals

class KagariUserMutedMenuTest {
    private val accountKey = MicroBlogKey("me", "mastodon.social")
    private val userKey = MicroBlogKey("42", "mastodon.social")

    private fun menu(
        handle: String,
        muted: Boolean,
    ): List<ActionMenu> =
        listOf(
            ActionMenu.Group(
                displayItem = ActionMenu.Item(text = ActionMenu.Item.Text.Raw("more")),
                actions = userActionsMenu(accountKey, userKey, handle, muted).toPersistentList(),
            ),
        )

    @Test
    fun unmutingKeepsTheHandleTheMenuWasBuiltWith() {
        assertEquals(
            menu("@alice@mastodon.social", muted = false),
            menu("@alice@mastodon.social", muted = true).kagariWithUserMuted(accountKey, userKey, "@alice", muted = false),
        )
    }

    @Test
    fun mutingSwapsOnlyTheMuteItem() {
        assertEquals(
            menu("@alice@mastodon.social", muted = true),
            menu("@alice@mastodon.social", muted = false).kagariWithUserMuted(accountKey, userKey, "@alice", muted = true),
        )
    }
}
