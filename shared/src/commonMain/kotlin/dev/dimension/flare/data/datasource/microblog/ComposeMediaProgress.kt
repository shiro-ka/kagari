package dev.dimension.flare.data.datasource.microblog

import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
public enum class ComposeMediaPhase {
    Uploading,
    UploadingVideo,
    ProcessingVideo,
}

@HiddenFromObjC
public class ComposeMediaProgress(
    private val onReport: (index: Int, fraction: Float, phase: ComposeMediaPhase) -> Unit,
) : AbstractCoroutineContextElement(Key) {
    public companion object Key : CoroutineContext.Key<ComposeMediaProgress>

    public fun report(
        index: Int,
        fraction: Float,
        phase: ComposeMediaPhase = ComposeMediaPhase.Uploading,
    ) {
        onReport(index, fraction.coerceIn(0f, 1f), phase)
    }
}

@HiddenFromObjC
public suspend fun composeMediaProgress(): ComposeMediaProgress? = currentCoroutineContext()[ComposeMediaProgress]
