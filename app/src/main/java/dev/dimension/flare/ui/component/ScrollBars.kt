package dev.dimension.flare.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

class ScrollBars {
    private val actions = mutableSetOf<() -> Unit>()

    fun register(action: () -> Unit) {
        actions += action
    }

    fun unregister(action: () -> Unit) {
        actions -= action
    }

    fun show() {
        actions.toList().forEach { it() }
    }
}

val LocalScrollBars = staticCompositionLocalOf<ScrollBars?> { null }

@Composable
fun ShowWithScrollBars(onShow: () -> Unit) {
    val bars = LocalScrollBars.current ?: return
    val latest by rememberUpdatedState(onShow)
    DisposableEffect(bars) {
        val action = { latest() }
        bars.register(action)
        onDispose { bars.unregister(action) }
    }
}
