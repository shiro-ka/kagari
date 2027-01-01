package dev.dimension.flare.data.repository

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

internal object KagariTimelineRefreshes {
    private val published =
        MutableSharedFlow<(String) -> Boolean>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val pagingKeys: SharedFlow<(String) -> Boolean> = published.asSharedFlow()

    fun emit(matches: (String) -> Boolean) {
        published.tryEmit(matches)
    }
}
