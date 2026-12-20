package dev.dimension.flare.data.network.bluesky

import io.ktor.client.plugins.api.createClientPlugin

internal class KagariServiceProxyConfig {
    var labelerProxy: String? = null
    var feedGeneratorProxy: String? = null
    var acceptLabelers: (() -> String?)? = null
}

internal val KagariServiceProxyPlugin =
    createClientPlugin("KagariServiceProxyPlugin", ::KagariServiceProxyConfig) {
        val labelerProxy = pluginConfig.labelerProxy
        val feedGeneratorProxy = pluginConfig.feedGeneratorProxy
        val acceptLabelers = pluginConfig.acceptLabelers
        onRequest { request, _ ->
            val method = request.url.pathSegments.lastOrNull()
            if (method?.startsWith("app.bsky.") == true) {
                acceptLabelers?.invoke()?.let { request.headers["atproto-accept-labelers"] = it }
            }
            when (method) {
                "com.atproto.moderation.createReport" -> {
                    if (labelerProxy != null) request.headers["Atproto-Proxy"] = labelerProxy
                }

                "app.bsky.feed.sendInteractions" -> {
                    if (feedGeneratorProxy != null) request.headers["Atproto-Proxy"] = feedGeneratorProxy
                }
            }
        }
    }
