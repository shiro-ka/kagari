package dev.dimension.flare.data.network.bluesky

import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.data.network.ktorClient
import dev.dimension.flare.model.MicroBlogKey
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class KagariAccountHttpClients {
    private val clients = MutableStateFlow<Map<MicroBlogKey?, HttpClient>>(emptyMap())

    operator fun get(accountKey: MicroBlogKey?): HttpClient {
        clients.value[accountKey]?.let { return it }
        val created = ktorClient(ProxyRef.forAccount(accountKey))
        var result = created
        clients.update { current ->
            val existing = current[accountKey]
            if (existing != null) {
                result = existing
                current
            } else {
                result = created
                current + (accountKey to created)
            }
        }
        if (result !== created) {
            created.close()
        }
        return result
    }
}
