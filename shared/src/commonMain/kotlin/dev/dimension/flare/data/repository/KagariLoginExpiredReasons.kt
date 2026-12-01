@file:OptIn(kotlin.concurrent.atomics.ExperimentalAtomicApi::class)

package dev.dimension.flare.data.repository

import dev.dimension.flare.data.io.FileStorage
import dev.dimension.flare.model.MicroBlogKey
import org.koin.mp.KoinPlatformTools
import kotlin.concurrent.atomics.AtomicReference

public object KagariLoginExpiredReasons {
    private const val FILE_NAME = "kagari_login_expired_reasons.txt"
    private const val MAX_PER_ACCOUNT = 5

    private val reasons = AtomicReference<Map<String, List<String>>?>(null)

    public fun record(
        accountKey: MicroBlogKey,
        reason: String,
    ) {
        val key = accountKey.toString()
        val line = reason.replace('\n', ' ').replace('\t', ' ')
        while (true) {
            val current = loaded()
            val history = current[key].orEmpty()
            if (history.lastOrNull()?.detail() == line.detail()) return
            val next = current + (key to (history + line).takeLast(MAX_PER_ACCOUNT))
            if (reasons.compareAndSet(current, next)) {
                save(next)
                return
            }
        }
    }

    public fun get(accountKey: MicroBlogKey): String? =
        loaded()[accountKey.toString()]
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString("\n")

    private fun String.detail(): String = substringBefore(" (")

    private fun loaded(): Map<String, List<String>> {
        reasons.load()?.let { return it }
        val read = read()
        reasons.compareAndSet(null, read)
        return reasons.load() ?: read
    }

    private fun fileStorage(): FileStorage? =
        KoinPlatformTools
            .defaultContext()
            .getOrNull()
            ?.getOrNull<FileStorage>()

    private fun read(): Map<String, List<String>> =
        try {
            val storage = fileStorage() ?: return emptyMap()
            val path = storage.dataStoreFile(FILE_NAME)
            if (!storage.exists(path)) return emptyMap()
            storage
                .read(path)
                .decodeToString()
                .lines()
                .mapNotNull { row ->
                    val index = row.indexOf('\t')
                    if (index <= 0) null else row.substring(0, index) to row.substring(index + 1)
                }.groupBy({ it.first }, { it.second })
        } catch (e: Exception) {
            emptyMap()
        }

    private fun save(value: Map<String, List<String>>) {
        try {
            val storage = fileStorage() ?: return
            val text =
                value.entries.joinToString("\n") { (key, lines) ->
                    lines.joinToString("\n") { "$key\t$it" }
                }
            val path = storage.dataStoreFile(FILE_NAME)
            path.parent?.let(storage::createDirectories)
            storage.write(path, text.encodeToByteArray())
        } catch (e: Exception) {
            return
        }
    }
}
