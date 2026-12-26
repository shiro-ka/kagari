package dev.dimension.flare.data.datasource.bluesky

import app.bsky.actor.GetProfileQueryParams
import app.bsky.actor.ProfileViewDetailed
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.data.network.bluesky.requireSuccess
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import sh.christian.ozone.api.Did
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private class KagariProfileViewLoad(
    val result: CompletableDeferred<ProfileViewDetailed>,
    val startedAt: Instant,
)

private val kagariProfileViewLoads = MutableStateFlow<Map<String, KagariProfileViewLoad>>(emptyMap())
private val kagariProfileViewTtl = 30.seconds

internal suspend fun BlueskyService.kagariProfileView(
    accountKey: MicroBlogKey,
    did: String,
    reuseLoaded: Boolean,
): ProfileViewDetailed {
    val key = "$accountKey $did"
    val now = Clock.System.now()
    val created = KagariProfileViewLoad(CompletableDeferred(), now)
    var load = created
    kagariProfileViewLoads.update { current ->
        val existing =
            current[key]?.takeIf {
                !it.result.isCompleted ||
                    (reuseLoaded && !it.result.isCancelled && now - it.startedAt < kagariProfileViewTtl)
            }
        if (existing != null) {
            load = existing
            current
        } else {
            load = created
            current.filterValues { !it.result.isCompleted || now - it.startedAt < kagariProfileViewTtl } + (key to created)
        }
    }
    if (load !== created) {
        try {
            return load.result.await()
        } catch (cause: Exception) {
            if (cause is CancellationException) throw cause
        }
        return getProfile(GetProfileQueryParams(actor = Did(did = did))).requireSuccess()
    }
    try {
        val view = getProfile(GetProfileQueryParams(actor = Did(did = did))).requireSuccess()
        created.result.complete(view)
        return view
    } catch (cause: Throwable) {
        kagariProfileViewLoads.update { if (it[key] === created) it - key else it }
        created.result.completeExceptionally(if (cause is CancellationException) IllegalStateException(cause) else cause)
        throw cause
    }
}
