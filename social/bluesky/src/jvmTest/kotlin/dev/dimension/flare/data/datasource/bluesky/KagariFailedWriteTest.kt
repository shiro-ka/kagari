package dev.dimension.flare.data.datasource.bluesky

import com.sun.net.httpserver.HttpServer
import dev.dimension.flare.data.datasource.microblog.InteractionGate
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.di.startProxyTestStore
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.mapper.bskyJson
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import sh.christian.ozone.api.model.JsonContent.Companion.encodeAsJsonContent
import java.net.InetSocketAddress
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KagariFailedWriteTest {
    private lateinit var proxyStore: AutoCloseable
    private lateinit var server: HttpServer
    private val accountKey = MicroBlogKey("did:plc:me", "bsky.social")

    @BeforeTest
    fun setUp() {
        proxyStore = startProxyTestStore()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/xrpc/") { exchange ->
            exchange.requestBody.readBytes()
            val body = """{"error":"InternalServerError","message":"broken"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(500, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
    }

    @AfterTest
    fun tearDown() {
        server.stop(0)
        proxyStore.close()
    }

    private fun service() = BlueskyService("http://127.0.0.1:${server.address.port}")

    @Test
    fun failedWritesAreReported() =
        runBlocking {
            val post = bskyJson.encodeAsJsonContent(buildJsonObject { put("text", JsonPrimitive("text")) })
            val lists = BlueskyListLoader(getService = ::service, accountKey = accountKey)
            val messages = BlueskyDirectMessageLoader(getService = ::service, accountKey = accountKey)
            val actions =
                mapOf<String, suspend () -> Any?>(
                    "post with a gate" to { createBlueskyPostWithGate(service(), accountKey, post, InteractionGate(allowQuote = false)) },
                    "delete a list" to { lists.delete("at://did:plc:me/app.bsky.graph.list/1") },
                    "delete a message" to { messages.deleteMessage(MicroBlogKey("room", "bsky.social"), MicroBlogKey("1", "bsky.social")) },
                    "leave a conversation" to { messages.leaveRoom(MicroBlogKey("room", "bsky.social")) },
                )
            assertEquals(emptyList(), actions.filter { (_, action) -> runCatching { action() }.isSuccess }.keys.toList())
        }
}
