package dev.dimension.flare.data.repository

import dev.dimension.flare.common.UploadMedia
import dev.dimension.flare.data.io.FileStorage
import dev.dimension.flare.model.MicroBlogKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.mp.KoinPlatformTools

public object KagariLoginExpiredReasons {
    private const val FILE_NAME = "kagari_login_expired_reasons.txt"
    private const val MAX_PER_ACCOUNT = 5

    private val mutex = Mutex()
    private var reasons: Map<String, List<String>>? = null

    public suspend fun record(
        accountKey: MicroBlogKey,
        reason: String,
    ) {
        val key = accountKey.toString()
        val line = reason.replace('\n', ' ').replace('\t', ' ')
        mutex.withLock {
            val current = loadedLocked() ?: return
            val history = current[key].orEmpty()
            if (history.lastOrNull()?.detail() == line.detail()) return
            val next = current + (key to (history + line).takeLast(MAX_PER_ACCOUNT))
            reasons = next
            save(next)
        }
    }

    public suspend fun get(accountKey: MicroBlogKey): String? =
        mutex.withLock {
            loadedLocked()
                ?.get(accountKey.toString())
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString("\n")
        }

    private fun String.detail(): String = substringBefore(" (")

    private suspend fun loadedLocked(): Map<String, List<String>>? = reasons ?: read()?.also { reasons = it }

    private fun fileStorage(): FileStorage? =
        KoinPlatformTools
            .defaultContext()
            .getOrNull()
            ?.getOrNull<FileStorage>()

    private suspend fun read(): Map<String, List<String>>? =
        try {
            val storage = fileStorage() ?: return null
            val path = storage.dataStoreFile(FILE_NAME)
            if (!storage.exists(path)) return emptyMap()
            storage
                .readAsync(path)
                .decodeToString()
                .lines()
                .mapNotNull { row ->
                    val index = row.indexOf('\t')
                    if (index <= 0) null else row.substring(0, index) to row.substring(index + 1)
                }.groupBy({ it.first }, { it.second })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    private suspend fun save(value: Map<String, List<String>>) {
        try {
            val storage = fileStorage() ?: return
            val text =
                value.entries.joinToString("\n") { (key, lines) ->
                    lines.joinToString("\n") { "$key\t$it" }
                }
            val path = storage.dataStoreFile(FILE_NAME)
            path.parent?.let(storage::createDirectories)
            storage.write(path, UploadMedia.fromBytes(FILE_NAME, text.encodeToByteArray(), "text/plain"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
    }
}
