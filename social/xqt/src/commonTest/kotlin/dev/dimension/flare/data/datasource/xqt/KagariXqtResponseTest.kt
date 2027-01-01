package dev.dimension.flare.data.datasource.xqt

import dev.dimension.flare.data.network.xqt.XQT_NOT_MUTING
import dev.dimension.flare.data.network.xqt.XqtRequestException
import dev.dimension.flare.data.network.xqt.failOnXqtError
import dev.dimension.flare.data.network.xqt.isXqtLoginExpired
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KagariXqtResponseTest {
    private val notMuting = """{"errors":[{"code":272,"message":"You are not muting the specified user."}]}"""

    private suspend fun send(
        status: HttpStatusCode,
        body: String,
    ) {
        HttpClient(MockEngine { respond(body, status) }) { failOnXqtError() }.post("https://x.test/")
    }

    @Test
    fun failuresUseTheMessageFromTwitter() =
        runTest {
            send(HttpStatusCode.OK, "{}")
            val limited =
                assertFailsWith<XqtRequestException> {
                    send(HttpStatusCode.TooManyRequests, """{"errors":[{"code":88,"message":"Rate limit exceeded"}]}""")
                }
            assertEquals("Rate limit exceeded", limited.message)
        }

    @Test
    fun alreadyDoneIsNotAFailure() =
        runTest {
            ignoringXqtErrors(XQT_NOT_MUTING) { send(HttpStatusCode.Forbidden, notMuting) }
            assertFailsWith<XqtRequestException> { ignoringXqtErrors { send(HttpStatusCode.Forbidden, notMuting) } }
            assertFailsWith<XqtRequestException> {
                ignoringXqtErrors(XQT_NOT_MUTING) { send(HttpStatusCode.BadGateway, "<html>502</html>") }
            }
        }

    @Test
    fun forbiddenActionsAreNotAnExpiredLogin() {
        assertTrue(isXqtLoginExpired(HttpStatusCode.OK, 215))
        assertTrue(isXqtLoginExpired(HttpStatusCode.Forbidden, null))
        assertTrue(isXqtLoginExpired(HttpStatusCode.Forbidden, 353))
        assertFalse(isXqtLoginExpired(HttpStatusCode.Forbidden, 272))
        assertFalse(isXqtLoginExpired(HttpStatusCode.Forbidden, 160))
        assertFalse(isXqtLoginExpired(HttpStatusCode.TooManyRequests, 88))
    }
}
