package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.data.datasource.microblog.paging.CacheableRemoteLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.model.tab.TimelineMergePolicy
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlin.test.Test
import kotlin.test.assertEquals

class MixedTimelineSourceKeysTest {
    private class KeyOnly(
        override val pagingKey: String,
    ) : CacheableRemoteLoader<UiTimelineV2> {
        override suspend fun load(
            pageSize: Int,
            request: PagingRequest,
        ): PagingResult<UiTimelineV2> = error("unused")
    }

    @Test
    fun readsSourcesOfStoredMixedKey() {
        val sources = listOf("home_alice@bsky.social", "home_r_bob@misskey.io", "list:12:34")
        val loader = MixedTimelinePageLoader(sources.map(::KeyOnly), TimelineMergePolicy.Time)

        assertEquals(sources, mixedTimelineSourceKeys(MIXED_REMOTE_KEY_PREFIX + loader.pagingKey))
        assertEquals(sources, mixedTimelineSourceKeys(loader.pagingKey))
    }

    @Test
    fun readsNestedMixedKey() {
        val inner = MixedTimelinePageLoader(listOf(KeyOnly("home_a@b")), TimelineMergePolicy.Time)
        val outer = MixedTimelinePageLoader(listOf(inner, KeyOnly("home_c@d")), TimelineMergePolicy.TimePerPage)

        val sources = mixedTimelineSourceKeys(MIXED_REMOTE_KEY_PREFIX + outer.pagingKey)

        assertEquals(listOf(inner.pagingKey, "home_c@d"), sources)
        assertEquals(listOf("home_a@b"), mixedTimelineSourceKeys(sources.first()))
    }

    @Test
    fun ignoresOtherKeys() {
        assertEquals(emptyList(), mixedTimelineSourceKeys("home_alice@bsky.social"))
        assertEquals(emptyList(), mixedTimelineSourceKeys("mixed-v2/mixed:Time:99:short"))
    }
}
