package dev.dimension.flare.data.datasource.bluesky

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals

class KagariPendingRecordsTest {
    @Test
    fun secondCreateWhileFirstIsRunningDoesNothing() =
        runTest {
            val records = KagariPendingRecords()
            val gate = CompletableDeferred<Unit>()
            var calls = 0
            val first =
                async {
                    records.create("at://post") {
                        calls++
                        gate.await()
                        "at://like/1"
                    }
                }
            yield()
            records.create("at://post") {
                calls++
                "at://like/2"
            }
            gate.complete(Unit)
            first.await()
            assertEquals(1, calls)
            assertEquals("at://like/1", records.awaitCreated("at://post"))
        }

    @Test
    fun createAfterFirstFinishedRunsAgain() =
        runTest {
            val records = KagariPendingRecords()
            var calls = 0
            records.create("at://post") {
                calls++
                "at://like/1"
            }
            records.create("at://post") {
                calls++
                "at://like/2"
            }
            assertEquals(2, calls)
            assertEquals("at://like/2", records.awaitCreated("at://post"))
        }

    @Test
    fun actionsOnTheSamePostRunInOrder() =
        runTest {
            val records = KagariPendingRecords()
            val gate = CompletableDeferred<Unit>()
            val log = mutableListOf<String>()
            val first =
                async {
                    records.serial("at://post") {
                        gate.await()
                        log += "unlike"
                    }
                }
            yield()
            val second =
                async {
                    records.serial("at://post") {
                        log += "like"
                    }
                }
            yield()
            records.serial("at://other") {
                log += "other"
            }
            gate.complete(Unit)
            first.await()
            second.await()
            assertEquals(listOf("other", "unlike", "like"), log)
        }
}
