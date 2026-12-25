package dev.dimension.flare.ui.screen.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.dimension.flare.data.datasource.microblog.ComposeData

internal class KagariDraftBaseline {
    var pending by mutableStateOf(false)
    var key by mutableStateOf<Any?>(null)
        private set
    var changed by mutableStateOf(true)

    fun take(value: Any) {
        key = value
        changed = false
        pending = false
    }

    fun matches(value: Any) = key != null && key == value
}

internal fun kagariDraftKey(
    data: ComposeData,
    medias: List<List<MediaData>>,
): Any =
    data.copy(
        medias = emptyList(),
        kagariThread = data.kagariThread.map { it.copy(medias = emptyList()) },
    ) to medias.map { list -> list.map { it.uri to it.textState.text.toString() } }
