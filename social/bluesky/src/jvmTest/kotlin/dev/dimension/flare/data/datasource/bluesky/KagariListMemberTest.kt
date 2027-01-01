package dev.dimension.flare.data.datasource.bluesky

import com.sun.net.httpserver.HttpServer
import dev.dimension.flare.data.network.bluesky.BlueskyService
import dev.dimension.flare.di.startProxyTestStore
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.util.Collections
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KagariListMemberTest {
    private lateinit var proxyStore: AutoCloseable
    private lateinit var server: HttpServer
    private val list = "at://did:plc:me/app.bsky.graph.list/1"
    private val members = Collections.synchronizedMap(linkedMapOf<String, String>())
    private var nextKey = 0

    @BeforeTest
    fun setUp() {
        proxyStore = startProxyTestStore()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/xrpc/") { exchange ->
            val request = exchange.requestBody.readBytes().decodeToString()
            val body =
                when (exchange.requestURI.path.substringAfterLast('/')) {
                    "app.bsky.actor.getProfile" -> {
                        val actor = Regex("actor=([^&]+)").find(exchange.requestURI.query)!!.groupValues[1]
                        """{"did":"$actor","handle":"user.test"}"""
                    }

                    "com.atproto.repo.listRecords" -> {
                        val records =
                            members.entries.joinToString(",") { (key, did) ->
                                """{"uri":"at://did:plc:me/app.bsky.graph.listitem/$key","cid":"$CID","value":{"${'$'}type":"app.bsky.graph.listitem","subject":"$did","list":"$list","createdAt":"2026-12-26T00:00:00Z"}}"""
                            }
                        """{"records":[$records]}"""
                    }

                    "com.atproto.repo.createRecord" -> {
                        val key = put(Regex("\"subject\":\"([^\"]+)\"").find(request)!!.groupValues[1])
                        """{"uri":"at://did:plc:me/app.bsky.graph.listitem/$key","cid":"$CID"}"""
                    }

                    "com.atproto.repo.deleteRecord" -> {
                        members.remove(Regex("\"rkey\":\"([^\"]+)\"").find(request)!!.groupValues[1])
                        "{}"
                    }

                    else -> error("Unexpected request")
                }.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
    }

    @AfterTest
    fun tearDown() {
        server.stop(0)
        proxyStore.close()
    }

    private fun put(did: String): String = "k${nextKey++}".also { members[it] = did }

    private fun loader() =
        BlueskyListMemberLoader(
            getService = { BlueskyService("http://127.0.0.1:${server.address.port}") },
            accountKey = MicroBlogKey("did:plc:me", "bsky.social"),
        )

    @Test
    fun addingSomeoneRemovedOnAnotherDeviceSendsTheRequest() =
        runBlocking {
            val loader = loader()
            loader.addMember(list, alice)
            members.clear()
            loader.addMember(list, alice)
            assertEquals(listOf(alice.id), members.values.toList())
        }

    @Test
    fun removingSomeoneAddedOnAnotherDeviceSendsTheRequest() =
        runBlocking {
            val loader = loader()
            loader.addMember(list, alice)
            put(bob.id)
            loader.removeMember(list, bob)
            assertEquals(listOf(alice.id), members.values.toList())
        }

    @Test
    fun addingAnExistingMemberDoesNotDuplicateIt() =
        runBlocking {
            put(alice.id)
            loader().addMember(list, alice)
            assertEquals(listOf(alice.id), members.values.toList())
        }

    private companion object {
        val alice = MicroBlogKey("did:plc:alice", "bsky.social")
        val bob = MicroBlogKey("did:plc:bob", "bsky.social")
        const val CID = "bafyreihdwdcefgh4dqkjv67uzcmw7ojee6xedzdetojuzjevtenxquvyku"
    }
}
