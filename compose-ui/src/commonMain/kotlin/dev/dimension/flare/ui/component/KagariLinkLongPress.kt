package dev.dimension.flare.ui.component

import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEach

public fun interface KagariLinkLongPress {
    public fun actionFor(uri: String): (() -> Unit)?
}

public val LocalKagariLinkLongPress: ProvidableCompositionLocal<KagariLinkLongPress?> =
    staticCompositionLocalOf { null }

internal suspend fun AwaitPointerEventScope.kagariWaitForLinkUp(
    uri: String,
    longPress: KagariLinkLongPress?,
): PointerInputChange? {
    val action = longPress?.actionFor(uri) ?: return waitForUpOrCancellation()
    var finished = false
    val up =
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            waitForUpOrCancellation().also { finished = true }
        }
    if (finished) return up
    action()
    do {
        val event = awaitPointerEvent()
        event.changes.fastForEach {
            if (it.pressed != it.previousPressed) it.consume()
        }
    } while (event.changes.fastAny { it.pressed })
    return null
}
