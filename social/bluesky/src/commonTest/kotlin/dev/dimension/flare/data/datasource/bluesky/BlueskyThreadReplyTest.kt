package dev.dimension.flare.data.datasource.bluesky

import app.bsky.feed.Post
import app.bsky.feed.PostReplyRef
import com.atproto.repo.StrongRef
import dev.dimension.flare.data.datasource.microblog.KagariPostedRef
import sh.christian.ozone.api.AtUri
import sh.christian.ozone.api.Cid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class BlueskyThreadReplyTest {
    private val firstUri = "at://did:plc:me/app.bsky.feed.post/1"
    private val secondUri = "at://did:plc:me/app.bsky.feed.post/2"

    @Test
    fun theFirstPostOfAThreadIsItsOwnRoot() {
        val posted = post(reply = null).kagariPostedRef(firstUri, "cid-1")

        assertEquals(KagariPostedRef(firstUri, "cid-1", firstUri, "cid-1"), posted)
    }

    @Test
    fun theNextPostRepliesToThePreviousOneUnderTheSameRoot() {
        val first = post(reply = null).kagariPostedRef(firstUri, "cid-1")
        val reply = first.toBlueskyReplyRef()
        val second = post(reply = reply).kagariPostedRef(secondUri, "cid-2")
        val third = second.toBlueskyReplyRef()

        assertEquals(StrongRef(AtUri(firstUri), Cid("cid-1")), reply.parent)
        assertEquals(StrongRef(AtUri(firstUri), Cid("cid-1")), reply.root)
        assertEquals(StrongRef(AtUri(secondUri), Cid("cid-2")), third.parent)
        assertEquals(StrongRef(AtUri(firstUri), Cid("cid-1")), third.root)
    }

    @Test
    fun aThreadStartedAsAReplyKeepsTheOriginalRoot() {
        val rootRef = StrongRef(AtUri("at://did:plc:other/app.bsky.feed.post/0"), Cid("cid-0"))
        val started = post(reply = PostReplyRef(root = rootRef, parent = rootRef)).kagariPostedRef(firstUri, "cid-1")

        assertEquals(rootRef, started.toBlueskyReplyRef().root)
        assertEquals(StrongRef(AtUri(firstUri), Cid("cid-1")), started.toBlueskyReplyRef().parent)
    }

    @Test
    fun aPreviousPostWithoutCidCannotBeRepliedTo() {
        assertFailsWith<IllegalArgumentException> { KagariPostedRef(firstUri).toBlueskyReplyRef() }
    }

    private fun post(reply: PostReplyRef?) =
        Post(
            text = "",
            createdAt = Instant.fromEpochMilliseconds(0),
            reply = reply,
        )
}
