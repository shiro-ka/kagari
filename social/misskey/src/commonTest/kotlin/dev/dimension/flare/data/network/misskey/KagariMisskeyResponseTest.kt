package dev.dimension.flare.data.network.misskey

import dev.dimension.flare.data.network.misskey.api.model.MisskeyException
import dev.dimension.flare.data.repository.RequireReLoginException
import dev.dimension.flare.model.MicroBlogKey
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KagariMisskeyResponseTest {
    private suspend fun send(
        status: HttpStatusCode,
        body: String,
    ) = HttpClient(MockEngine { respond(body, status) }) {
        failOnMisskeyError(MicroBlogKey("me", "misskey.test"))
    }.post("https://misskey.test/api/notes/reactions/create")

    @Test
    fun successfulResponsesPass() =
        runTest {
            assertEquals(HttpStatusCode.NoContent, send(HttpStatusCode.NoContent, "").status)
            assertEquals(HttpStatusCode.OK, send(HttpStatusCode.OK, """{"id":"1"}""").status)
        }

    @Test
    fun gatewayErrorsWithoutAMisskeyBodyFail() =
        runTest {
            assertFailsWith<IllegalStateException> { send(HttpStatusCode.BadGateway, "<html>502</html>") }
            assertFailsWith<IllegalStateException> { send(HttpStatusCode.TooManyRequests, "") }
        }

    @Test
    fun misskeyErrorsKeepTheirType() =
        runTest {
            val failure =
                assertFailsWith<MisskeyException> {
                    send(HttpStatusCode.BadRequest, """{"error":{"message":"No such note.","code":"NO_SUCH_NOTE"}}""")
                }
            assertEquals("NO_SUCH_NOTE", failure.error?.code)
            assertFailsWith<RequireReLoginException> {
                send(HttpStatusCode.Forbidden, """{"error":{"message":"denied","code":"PERMISSION_DENIED"}}""")
            }
        }
}
