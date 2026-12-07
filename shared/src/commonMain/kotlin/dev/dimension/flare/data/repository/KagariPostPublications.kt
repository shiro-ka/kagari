package dev.dimension.flare.data.repository

import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

internal object KagariPostPublications {
    private val published =
        MutableSharedFlow<MicroBlogKey>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val accounts: SharedFlow<MicroBlogKey> = published.asSharedFlow()

    fun emit(account: MicroBlogKey) {
        published.tryEmit(account)
    }
}
