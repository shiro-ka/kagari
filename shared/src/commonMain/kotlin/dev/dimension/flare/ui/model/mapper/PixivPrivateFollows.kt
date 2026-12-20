package dev.dimension.flare.ui.model.mapper

import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.native.HiddenFromObjC
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@HiddenFromObjC
public object PixivPrivateFollows {
    private val scope: CoroutineScope by koinInject()
    private val fetchers = MutableStateFlow<Map<MicroBlogKey, suspend () -> Set<MicroBlogKey>>>(emptyMap())
    private val requested = MutableStateFlow<Set<MicroBlogKey>>(emptySet())
    private val following = MutableStateFlow<Map<MicroBlogKey, Set<MicroBlogKey>>>(emptyMap())
    private val failedAt = MutableStateFlow<Map<MicroBlogKey, Instant>>(emptyMap())
    private val retryAfter = 1.minutes

    public val state: StateFlow<Map<MicroBlogKey, Set<MicroBlogKey>>> = following.asStateFlow()

    public fun register(
        accountKey: MicroBlogKey,
        fetch: suspend () -> Set<MicroBlogKey>,
    ) {
        fetchers.update { it + (accountKey to fetch) }
    }

    public fun request(accountKey: MicroBlogKey) {
        val fetch = fetchers.value[accountKey] ?: return
        val now = Clock.System.now()
        if (failedAt.value[accountKey]?.let { now - it < retryAfter } == true) return
        var started = false
        requested.update { current ->
            started = accountKey !in current
            current + accountKey
        }
        if (!started) return
        scope.launch {
            runCatching { fetch() }
                .onSuccess { users ->
                    following.update { it + (accountKey to users) }
                    failedAt.update { it - accountKey }
                }.onFailure {
                    failedAt.update { it + (accountKey to Clock.System.now()) }
                    requested.update { it - accountKey }
                }
        }
    }

    public fun update(
        accountKey: MicroBlogKey,
        userKey: MicroBlogKey,
        isPrivate: Boolean,
    ) {
        following.update { current ->
            val users = current[accountKey] ?: return@update current
            val next = if (isPrivate) users + userKey else users - userKey
            if (next == users) current else current + (accountKey to next)
        }
    }
}
