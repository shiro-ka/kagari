package dev.dimension.flare.data.network.bluesky

import dev.dimension.flare.common.JSON
import dev.dimension.flare.model.MicroBlogKey
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal object KagariAtprotoRepos {
    private val cacheTtl = 10.minutes
    private val clients = KagariAccountHttpClients()
    private val pdsCache = MutableStateFlow<Map<String, Pair<String?, Instant>>>(emptyMap())

    internal class Page(
        val records: List<JsonObject>,
        val cursor: String?,
    )

    suspend fun pds(
        accountKey: MicroBlogKey?,
        did: String,
    ): String? {
        val now = Clock.System.now()
        pdsCache.value[did]
            ?.takeIf { now - it.second < cacheTtl }
            ?.let { return it.first }
        val endpoint = resolvePds(accountKey, did)
        pdsCache.update { current -> current.filterValues { now - it.second < cacheTtl } + (did to (endpoint to now)) }
        return endpoint
    }

    suspend fun listRecords(
        accountKey: MicroBlogKey?,
        did: String,
        collection: String,
        limit: Int,
        cursor: String?,
    ): Page? {
        val pds = pds(accountKey, did) ?: return null
        val url =
            URLBuilder(pds)
                .apply {
                    appendPathSegments("xrpc", "com.atproto.repo.listRecords")
                    parameters.append("repo", did)
                    parameters.append("collection", collection)
                    parameters.append("limit", limit.coerceIn(1, 100).toString())
                    cursor?.let { parameters.append("cursor", it) }
                }.build()
        val response = getJson(accountKey, url) as? JsonObject ?: return null
        return Page(
            records = (response["records"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty(),
            cursor = response.string("cursor"),
        )
    }

    private suspend fun resolvePds(
        accountKey: MicroBlogKey?,
        did: String,
    ): String? {
        val document = getJson(accountKey, didDocumentUrl(did)) as? JsonObject ?: return null
        val endpoint =
            (document["service"] as? JsonArray)
                ?.mapNotNull { it as? JsonObject }
                ?.firstOrNull { service ->
                    val id = service.string("id")
                    id == "#atproto_pds" || id == "$did#atproto_pds"
                }?.string("serviceEndpoint")
                ?.trimEnd('/')
                ?: return null
        val url = runCatching { Url(endpoint) }.getOrNull() ?: return null
        if (url.protocol != URLProtocol.HTTPS) {
            return null
        }
        return endpoint
    }

    private suspend fun getJson(
        accountKey: MicroBlogKey?,
        url: Url,
    ): JsonElement? {
        val response = clients[accountKey].get(url)
        if (response.status == HttpStatusCode.TooManyRequests || response.status.value >= 500) {
            throw IllegalStateException("HTTP ${response.status.value}")
        }
        if (response.status != HttpStatusCode.OK) {
            return null
        }
        return JSON.parseToJsonElement(response.bodyAsText())
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
}
