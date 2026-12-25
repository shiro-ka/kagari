package dev.dimension.flare.data.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class FetchErrorsTest {
    @Test
    fun browserFetchErrorCanBeCaughtAsException() =
        runTest {
            val failure = Error("Fail to fetch")
            val thrown = assertFailsWith<IOException> { fetchErrorsAsIOException { throw failure } }
            assertNull(thrown.message)
            assertSame(failure, thrown.cause)
        }

    @Test
    fun cancellationIsNotConverted() =
        runTest {
            val cancellation = CancellationException("closed")
            assertSame(cancellation, runCatching { fetchErrorsAsIOException { throw cancellation } }.exceptionOrNull())
        }
}
