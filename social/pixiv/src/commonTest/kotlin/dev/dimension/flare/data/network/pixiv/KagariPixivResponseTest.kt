package dev.dimension.flare.data.network.pixiv

import dev.dimension.flare.data.platform.PixivCredential
import dev.dimension.flare.model.MicroBlogKey
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KagariPixivResponseTest {
    private suspend fun send(
        status: HttpStatusCode,
        body: String,
    ) = HttpClient(MockEngine { respond(body, status) }) { failOnPixivError() }.get("https://pixiv.test/")

    private fun credential(token: String) =
        PixivCredential(
            accessToken = token,
            refreshToken = "refresh",
            expiresAtEpochSeconds = Long.MAX_VALUE,
            userId = 1,
            clientId = "id",
            clientSecret = "secret",
        )

    @Test
    fun failuresUseTheMessageFromPixiv() =
        runTest {
            assertEquals(HttpStatusCode.OK, send(HttpStatusCode.OK, """{"illusts":[]}""").status)
            val limited =
                assertFailsWith<IllegalStateException> {
                    send(HttpStatusCode.Forbidden, """{"error":{"user_message":"","message":"Rate Limit","reason":""}}""")
                }
            assertEquals("Rate Limit", limited.message)
            val missing =
                assertFailsWith<IllegalStateException> {
                    send(HttpStatusCode.NotFound, """{"error":{"user_message":"該当作品は削除されました","message":""}}""")
                }
            assertEquals("該当作品は削除されました", missing.message)
            assertFailsWith<IllegalStateException> { send(HttpStatusCode.BadGateway, "<html>502</html>") }
        }

    @Test
    fun expiredTokensAreRefreshedBeforeFailing() =
        runTest {
            val old = credential("old")
            val client =
                HttpClient(
                    MockEngine { request ->
                        val fresh = request.headers[HttpHeaders.Authorization] == "Bearer new"
                        respond("{}", if (fresh) HttpStatusCode.OK else HttpStatusCode.Unauthorized)
                    },
                ) {
                    failOnPixivError()
                    install(PixivAuthPlugin) {
                        accountKey = MicroBlogKey("1", "pixiv.net")
                        credentialFlow = flowOf(old)
                        refreshToken = { _, _, _ -> credential("new") }
                    }
                }
            assertEquals(HttpStatusCode.OK, client.get("https://pixiv.test/").status)
        }
}
