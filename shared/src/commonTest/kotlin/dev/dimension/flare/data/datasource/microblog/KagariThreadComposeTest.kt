package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class KagariThreadComposeTest {
    @Test
    fun eachPostRepliesToThePreviousOne() =
        runTest {
            val source = ThreadComposeSource()
            val posted = mutableListOf<Int>()

            source.kagariComposeThread(listOf(ComposeData("a"), ComposeData("b"), ComposeData("c")), 0, null, {}) { index, _ -> posted += index }

            assertEquals(listOf("a", "b", "c"), source.sent.map { it.first.content })
            assertEquals(listOf(null, "post-0", "post-1"), source.sent.map { it.second?.id })
            assertEquals(listOf(0, 1, 2), posted)
        }

    @Test
    fun anInvalidPostStopsTheThreadBeforeAnythingIsSent() =
        runTest {
            val source = ThreadComposeSource(maxLength = 3)

            assertFailsWith<IllegalArgumentException> {
                source.kagariComposeThread(listOf(ComposeData("ok"), ComposeData("too long")), 0, null, {}) { _, _ -> }
            }
            assertEquals(0, source.sent.size)
        }

    @Test
    fun aFailedThreadResumesFromThePostThatFailed() =
        runTest {
            val source = ThreadComposeSource(failAt = 1)
            val items = listOf(ComposeData("a"), ComposeData("b"), ComposeData("c"))
            var last: Pair<Int, KagariPostedRef>? = null

            assertFailsWith<IllegalStateException> {
                source.kagariComposeThread(items, 0, null, {}) { index, posted -> last = index + 1 to posted }
            }
            val resume = requireNotNull(last)
            assertEquals(1, resume.first)

            source.failAt = null
            source.kagariComposeThread(items, resume.first, resume.second, {}) { index, posted -> last = index + 1 to posted }

            assertEquals(listOf("a", "b", "c"), source.sent.map { it.first.content })
            assertEquals("post-0", source.sent[1].second?.id)
            assertEquals(3, last.first)
        }

    @Test
    fun resumingAfterTheLastPostSucceedsWithoutSending() =
        runTest {
            val source = ThreadComposeSource()
            val items = listOf(ComposeData("a"), ComposeData("b"))
            var last: Pair<Int, KagariPostedRef>? = null
            source.kagariComposeThread(items, 0, null, {}) { index, posted -> last = index + 1 to posted }
            val resume = requireNotNull(last)

            source.kagariComposeThread(items, resume.first, resume.second, {}) { _, _ -> error("nothing is left to post") }

            assertEquals(2, source.sent.size)
        }

    @Test
    fun resumingWithoutThePreviousPostIsRejected() =
        runTest {
            val source = ThreadComposeSource()

            assertFailsWith<IllegalArgumentException> {
                source.kagariComposeThread(listOf(ComposeData("a"), ComposeData("b")), 1, null, {}) { _, _ -> }
            }
            assertNull(source.sent.firstOrNull())
        }

    @Test
    fun accountsWithoutThreadsAreRejected() =
        runTest {
            val source = ThreadComposeSource(supportsThread = false)

            assertFailsWith<IllegalArgumentException> {
                source.kagariComposeThread(listOf(ComposeData("a"), ComposeData("b")), 0, null, {}) { _, _ -> }
            }
            assertEquals(0, source.sent.size)
        }
}

private class ThreadComposeSource(
    private val maxLength: Int = 100,
    var failAt: Int? = null,
    private val supportsThread: Boolean = true,
) : ComposeDataSource {
    override val accountKey = MicroBlogKey("test", "example.com")
    val sent = mutableListOf<Pair<ComposeData, KagariPostedRef?>>()

    override val kagariSupportsThread: Boolean
        get() = supportsThread

    override suspend fun kagariPublishThreadItem(
        data: ComposeData,
        parent: KagariPostedRef?,
        progress: () -> Unit,
    ): KagariPostedRef {
        check(sent.size != failAt) { "failed" }
        val posted = KagariPostedRef(id = "post-${sent.size}")
        sent += data to parent
        return posted
    }

    override suspend fun publish(
        data: ComposeData,
        progress: () -> Unit,
    ) {
        error("unused")
    }

    override fun composeConfig(type: ComposeType) = ComposeConfig(text = ComposeConfig.Text(maxLength))

    override fun homeTimeline(): Nothing = error("unused")

    override fun userTimeline(
        userKey: MicroBlogKey,
        mediaOnly: Boolean,
    ): Nothing = error("unused")

    override fun context(statusKey: MicroBlogKey): Nothing = error("unused")

    override fun searchStatus(query: String): Nothing = error("unused")

    override fun searchUser(query: String): Nothing = error("unused")

    override fun discoverUsers(): Nothing = error("unused")

    override fun discoverStatuses(): Nothing = error("unused")

    override fun discoverHashtags(): Nothing = error("unused")

    override fun following(userKey: MicroBlogKey): Nothing = error("unused")

    override fun fans(userKey: MicroBlogKey): Nothing = error("unused")

    override suspend fun profileTabs(userKey: MicroBlogKey): Nothing = error("unused")
}
