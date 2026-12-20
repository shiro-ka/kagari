package dev.dimension.flare.common

import kotlin.math.roundToInt
import kotlin.native.HiddenFromObjC

public interface InAppNotification {
    public fun onProgress(
        message: Message,
        progress: Int,
        total: Int,
    )

    public fun onSuccess(message: Message)

    public fun onError(
        message: Message,
        throwable: Throwable,
    )
}

public enum class Message {
    Compose,
    LoginExpired,
    Plugin,
}

@HiddenFromObjC
public data class ComposeUploadProgress(
    val fraction: Float,
    val mediaIndex: Int,
    val mediaCount: Int,
    val video: Boolean,
    val processing: Boolean,
)

@HiddenFromObjC
public interface ComposeUploadNotification {
    public fun onComposeUpload(progress: ComposeUploadProgress)
}

internal fun InAppNotification.onComposeUpload(progress: ComposeUploadProgress) {
    if (this is ComposeUploadNotification) {
        onComposeUpload(progress)
    } else {
        onProgress(Message.Compose, (progress.fraction * COMPOSE_UPLOAD_SCALE).roundToInt(), COMPOSE_UPLOAD_SCALE)
    }
}

private const val COMPOSE_UPLOAD_SCALE = 1000
