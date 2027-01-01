package dev.dimension.flare.data.datasource.microblog.datasource

import androidx.compose.runtime.Immutable
import dev.dimension.flare.model.MicroBlogKey

public interface KagariPostEditDataSource {
    public suspend fun kagariPostEditDetail(statusKey: MicroBlogKey): KagariPostEditDetail

    public suspend fun kagariSavePostEdit(
        statusKey: MicroBlogKey,
        text: String,
        alts: List<String>,
    ): KagariPostEditFailure?
}

@Immutable
public data class KagariPostEditDetail(
    val text: String,
    val media: List<KagariPostEditMedia>,
    val deadlineEpochMillis: Long,
)

@Immutable
public data class KagariPostEditMedia(
    val previewUrl: String?,
    val alt: String,
    val isVideo: Boolean,
)

public enum class KagariPostEditFailure {
    Expired,
    LinkChanged,
    Rejected,
    Unconfirmed,
    RevertFailed,
    Failed,
}
