package dev.dimension.flare.data.datasource.bluesky

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class KagariPendingRecords {
    private val records = MutableStateFlow<Map<String, CompletableDeferred<String>>>(emptyMap())

    suspend fun create(
        subjectUri: String,
        block: suspend () -> String,
    ) {
        val deferred = CompletableDeferred<String>()
        records.update { it + (subjectUri to deferred) }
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
