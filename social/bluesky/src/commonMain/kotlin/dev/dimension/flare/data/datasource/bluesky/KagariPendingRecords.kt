package dev.dimension.flare.data.datasource.bluesky

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class KagariPendingRecords {
    private val records = MutableStateFlow<Map<String, CompletableDeferred<String>>>(emptyMap())
    private val locksGuard = Mutex()
    private val locks = mutableMapOf<String, Pair<Mutex, Int>>()

    suspend fun serial(
        subjectUri: String,
        block: suspend () -> Unit,
    ) {
        val lock =
            locksGuard.withLock {
                val (mutex, count) = locks[subjectUri] ?: (Mutex() to 0)
                locks[subjectUri] = mutex to count + 1
                mutex
            }
        try {
            lock.withLock { block() }
        } finally {
            withContext(NonCancellable) {
                locksGuard.withLock {
                    val (mutex, count) = locks.getValue(subjectUri)
                    if (count <= 1) locks.remove(subjectUri) else locks[subjectUri] = mutex to count - 1
                }
            }
        }
    }

    suspend fun create(
        subjectUri: String,
        block: suspend () -> String,
    ) {
        val deferred = CompletableDeferred<String>()
        var started = false
        records.update { current ->
            val existing = current[subjectUri]
            started = existing == null || existing.isCompleted
            if (started) current + (subjectUri to deferred) else current
        }
        if (!started) return
        try {
            deferred.complete(block())
        } catch (e: Exception) {
            deferred.completeExceptionally(e)
            records.update { if (it[subjectUri] === deferred) it - subjectUri else it }
            throw e
        }
    }

    suspend fun awaitCreated(subjectUri: String): String? {
        val deferred = records.value[subjectUri] ?: return null
        records.update { if (it[subjectUri] === deferred) it - subjectUri else it }
        return try {
            deferred.await()
        } catch (e: CancellationException) {
            if (deferred.isCancelled) null else throw e
        } catch (e: Exception) {
            null
        }
    }
}
