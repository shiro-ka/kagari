package dev.dimension.flare.data.datasource.microblog

import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.data.network.ktorClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow

public interface KagariRealtimeSource {
    public fun kagariHomeNewPosts(): Flow<Unit>
}

public data class KagariSocketTarget(
    val url: String,
    val messages: List<String> = emptyList(),
)

public fun kagariWebSocketSignal(
    proxy: ProxyRef,
    target: suspend () -> KagariSocketTarget?,
    matches: (String) -> Boolean,
): Flow<Unit> =
    channelFlow {
        val signal = this
        val client = ktorClient(proxy) { install(WebSockets) }
        try {
            var wait = KAGARI_RECONNECT_MIN_MS
            while (true) {
                try {
                    val resolved = target() ?: return@channelFlow
                    client.webSocket(urlString = resolved.url) {
                        resolved.messages.forEach { send(Frame.Text(it)) }
                        wait = KAGARI_RECONNECT_MIN_MS
                        for (frame in incoming) {
                            if (frame is Frame.Text && matches(frame.readText())) {
                                signal.trySend(Unit)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
                delay(wait)
                wait = (wait * 2).coerceAtMost(KAGARI_RECONNECT_MAX_MS)
            }
        } finally {
            client.close()
        }
    }

private const val KAGARI_RECONNECT_MIN_MS = 5_000L
private const val KAGARI_RECONNECT_MAX_MS = 300_000L
