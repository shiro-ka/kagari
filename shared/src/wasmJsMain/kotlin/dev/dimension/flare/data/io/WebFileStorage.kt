@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package dev.dimension.flare.data.io

import dev.dimension.flare.common.UploadMedia
import kotlinx.coroutines.CompletableDeferred
import okio.Buffer
import okio.Path
import okio.Path.Companion.toPath
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.khronos.webgl.set
import org.koin.core.annotation.Single
import kotlin.js.js

@Single(binds = [FileStorage::class])
internal class WebFileStorage : FileStorage {
    private val root: Path = "/flare".toPath()
    private val pending = mutableMapOf<Path, ByteArray>()

    init {
        idbKeys { keys ->
            val stored = keys?.split('\n')?.filter { it.isNotEmpty() }?.map { it.toPath() }.orEmpty()
            if (stored.isNotEmpty()) {
                updateIndex(FILES_KEY) { it.addAll(stored) }
                updateIndex(DIRECTORIES_KEY) { index -> stored.mapNotNull { it.parent }.flatMap { ancestors(it).toList() }.count(index::add) > 0 }
            }
        }
    }

    override fun dataStoreFile(fileName: String): Path = root.resolve(fileName)

    override fun draftMediaFile(
        groupId: String,
        fileName: String,
    ): Path =
        root
            .resolve("draft_media")
            .resolve(groupId)
            .resolve(fileName)

    override fun exists(path: Path): Boolean = path in pending || path in loadIndex(FILES_KEY) || path in loadIndex(DIRECTORIES_KEY)

    override fun createDirectories(path: Path) {
        updateIndex(DIRECTORIES_KEY) { index -> ancestors(path).count(index::add) > 0 }
    }

    override fun write(
        path: Path,
        bytes: ByteArray,
    ) {
        put(path, bytes.copyOf()) {}
    }

    override fun read(path: Path): ByteArray =
        checkNotNull(pending[path]) { "File not found: $path" }
            .copyOf()

    override suspend fun readAsync(path: Path): ByteArray {
        pending[path]?.let { return it.copyOf() }
        val done = CompletableDeferred<Uint8Array?>()
        var reached = false
        idbGet(path.toString()) { value, ok ->
            reached = ok
            done.complete(value)
        }
        val value = done.await()
        if (value == null) {
            if (reached) updateIndex(FILES_KEY) { it.remove(path) }
            error("File not found: $path")
        }
        return value.toByteArray()
    }

    override suspend fun write(
        path: Path,
        media: UploadMedia,
    ) {
        val buffer = Buffer()
        media.forEachChunk { bytes, count -> buffer.write(bytes, 0, count) }
        val done = CompletableDeferred<Boolean>()
        put(path, buffer.readByteArray()) { done.complete(it) }
        check(done.await()) { "Unable to save: $path" }
    }

    override fun delete(path: Path) {
        pending -= path
        updateIndex(FILES_KEY) { it.remove(path) }
        updateIndex(DIRECTORIES_KEY) { it.remove(path) }
        idbDelete(path.toString())
    }

    override fun list(path: Path): List<Path> =
        (loadIndex(FILES_KEY).asSequence() + loadIndex(DIRECTORIES_KEY).asSequence() + pending.keys.asSequence())
            .filter { it.parent == path }
            .distinct()
            .toList()
            .sorted()

    private fun put(
        path: Path,
        bytes: ByteArray,
        done: (Boolean) -> Unit,
    ) {
        path.parent?.let(::createDirectories)
        pending[path] = bytes
        idbPut(path.toString(), bytes.toUint8Array()) { ok ->
            if (ok) updateIndex(FILES_KEY) { it.add(path) }
            if (pending[path] === bytes) pending -= path
            done(ok)
        }
    }

    private companion object {
        const val FILES_KEY = "kagari_web_file_storage_files"
        const val DIRECTORIES_KEY = "kagari_web_file_storage_directories"

        fun ancestors(path: Path): Sequence<Path> = generateSequence(path) { it.parent }

        fun loadIndex(key: String): MutableSet<Path> =
            localStorageGet(key)
                ?.split('\n')
                ?.filter { it.isNotEmpty() }
                ?.map { it.toPath() }
                ?.toMutableSet()
                ?: mutableSetOf()

        fun updateIndex(
            key: String,
            change: (MutableSet<Path>) -> Boolean,
        ) {
            val index = loadIndex(key)
            if (change(index)) localStorageSet(key, index.joinToString("\n"))
        }
    }
}

private fun ByteArray.toUint8Array(): Uint8Array = Uint8Array(size).also { array -> forEachIndexed { i, byte -> array[i] = byte } }

private fun Uint8Array.toByteArray(): ByteArray = ByteArray(length) { this[it] }

private fun localStorageGet(key: String): String? = js("(() => { try { return globalThis.localStorage?.getItem(key) ?? null; } catch (e) { return null; } })()")

private fun localStorageSet(
    key: String,
    value: String,
): Unit = js("(() => { try { globalThis.localStorage?.setItem(key, value); } catch (e) {} })()")

private fun idbPut(
    key: String,
    value: Uint8Array,
    done: (Boolean) -> Unit,
): Unit =
    js(
        "(() => { const open = indexedDB.open('kagari-files', 1); open.onupgradeneeded = () => open.result.createObjectStore('files'); open.onerror = () => done(false); open.onsuccess = () => { const db = open.result; const tx = db.transaction('files', 'readwrite'); tx.objectStore('files').put(value, key); tx.oncomplete = () => { db.close(); done(true); }; tx.onerror = () => { db.close(); done(false); }; }; })()",
    )

private fun idbGet(
    key: String,
    done: (Uint8Array?, Boolean) -> Unit,
): Unit =
    js(
        "(() => { const open = indexedDB.open('kagari-files', 1); open.onupgradeneeded = () => open.result.createObjectStore('files'); open.onerror = () => done(null, false); open.onsuccess = () => { const db = open.result; const request = db.transaction('files', 'readonly').objectStore('files').get(key); request.onsuccess = () => { db.close(); done(request.result ?? null, true); }; request.onerror = () => { db.close(); done(null, false); }; }; })()",
    )

private fun idbKeys(done: (String?) -> Unit): Unit =
    js(
        "(() => { try { const open = indexedDB.open('kagari-files', 1); open.onupgradeneeded = () => open.result.createObjectStore('files'); open.onerror = () => done(null); open.onsuccess = () => { const db = open.result; const request = db.transaction('files', 'readonly').objectStore('files').getAllKeys(); request.onsuccess = () => { db.close(); done(request.result.map(String).join('\\n')); }; request.onerror = () => { db.close(); done(null); }; }; } catch (e) { done(null); } })()",
    )

private fun idbDelete(key: String): Unit =
    js(
        "(() => { const open = indexedDB.open('kagari-files', 1); open.onupgradeneeded = () => open.result.createObjectStore('files'); open.onsuccess = () => { const db = open.result; const tx = db.transaction('files', 'readwrite'); tx.objectStore('files').delete(key); tx.oncomplete = () => db.close(); }; })()",
    )
