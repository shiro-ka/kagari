package dev.dimension.flare.data.datasource.microblog.datasource

import androidx.compose.runtime.Immutable
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.render.UiDateTime

public interface KagariPostVersionsDataSource {
    public suspend fun kagariPostVersions(statusKey: MicroBlogKey): List<KagariPostVersion>
}

@Immutable
public data class KagariPostVersion(
    val text: String,
    val time: UiDateTime,
    val edited: Boolean,
)
