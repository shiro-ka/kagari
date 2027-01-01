package dev.dimension.flare.ui.route

import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KagariInAppOnlyDeeplinkTest {
    private val accountType = AccountType.Specific(MicroBlogKey("me", "bsky.social"))
    private val statusKey = MicroBlogKey("at://did:plc:me/app.bsky.feed.post/1", "bsky.social")

    @Test
    fun stateChangingRoutesAreInAppOnly() {
        assertTrue(KagariPinPostRoute(statusKey, accountType, pin = true).toUri().isKagariInAppOnlyDeeplink())
        assertTrue(
            KagariMuteThreadRoute(statusKey, accountType, rootUri = "at://did:plc:me/app.bsky.feed.post/1", mute = true)
                .toUri()
                .isKagariInAppOnlyDeeplink(),
        )
    }

    @Test
    fun postEventLinksAreInAppOnly() {
        assertTrue("flare-event://0a0b".isKagariInAppOnlyDeeplink())
    }

    @Test
    fun otherLinksAreNotInAppOnly() {
        assertFalse(DeeplinkRoute.Login.toUri().isKagariInAppOnlyDeeplink())
        assertFalse(KagariInteractionGateRoute(statusKey, accountType).toUri().isKagariInAppOnlyDeeplink())
        assertFalse("https://bsky.app/profile/me".isKagariInAppOnlyDeeplink())
    }
}
