@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package dev.dimension.flare.data.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.InterProcessCoordinator
import androidx.datastore.core.ReadScope
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.use
import dev.dimension.flare.data.io.FileStorage
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import okio.Buffer
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import org.w3c.dom.StorageEvent
import org.w3c.dom.events.Event
import kotlin.js.js

internal actual fun <T> createDataStoreStorage(
    name: String,
    serializer: OkioSerializer<T>,
    @Suppress("UNUSED_PARAMETER") fileStorage: FileStorage,
): Storage<T> =
    LocalStorageDataStoreStorage(
        serializer = serializer,
        name = name,
    )

private class LocalStorageDataStoreStorage<T>(
    private val serializer: OkioSerializer<T>,
    private val name: String,
) : Storage<T> {
    private val coordinator by lazy { LocalStorageCoordinator(name) }

    override fun createConnection(): StorageConnection<T> = LocalStorageConnection(name, serializer, coordinator)
}

private class LocalStorageConnection<T>(
    private val name: String,
    private val serializer: OkioSerializer<T>,
    override val coordinator: LocalStorageCoordinator,
) : StorageConnection<T> {
    private var closed = false

    override suspend fun <R> readScope(block: suspend ReadScope<T>.(locked: Boolean) -> R): R {
        checkNotClosed()
        return coordinator.tryLock { locked ->
            LocalStorageReadScope(name, serializer).use { block(it, locked) }
        }
    }

    override suspend fun writeScope(block: suspend WriteScope<T>.() -> Unit) {
        checkNotClosed()
        coordinator.lock {
            LocalStorageWriteScope(name, serializer).use { block(it) }
        }
    }

    private fun checkNotClosed() {
        check(!closed) { "StorageConnection has already been disposed." }
    }

    override fun close() {
        closed = true
        coordinator.removeStorageEventListener()
    }
}

private open class LocalStorageReadScope<T>(
    private val name: String,
    private val serializer: OkioSerializer<T>,
) : ReadScope<T> {
    private var closed = false

    protected fun checkClose() {
        check(!closed) { "This scope has already been closed." }
    }

    override suspend fun readData(): T {
        checkClose()
        val stringData = readStoredString(name)
        if (stringData.isNullOrEmpty()) {
            return serializer.defaultValue
        }
        val bytes =
            stringData.decodeBase64()
                ?: throw CorruptionException("Unable to decode Base64 stored data.")
        val buffer = Buffer().write(bytes)
        try {
            return serializer.readFrom(buffer)
        } catch (ex: Exception) {
            if (ex is CorruptionException) throw ex
            throw CorruptionException("Unable to deserialize stored data.", ex)
        }
    }

    override fun close() {
        closed = true
    }
}

private class LocalStorageWriteScope<T>(
    private val name: String,
    private val serializer: OkioSerializer<T>,
) : LocalStorageReadScope<T>(name, serializer),
    WriteScope<T> {
    override suspend fun writeData(value: T) {
        checkClose()
        val buffer = Buffer()
        serializer.writeTo(value, buffer)
        val stringData = buffer.readByteArray().toByteString().base64()
        writeStoredString(name, stringData)
    }
}

private class LocalStorageCoordinator(
    name: String,
) : InterProcessCoordinator {
    private val versionKey = "datastore_LOCAL_${name}_version"

    private val updateNotificationsMutable = MutableStateFlow(1)
    override val updateNotifications: Flow<Unit> = updateNotificationsMutable.drop(1).map {}

    private val storageEventListener: (Event) -> Unit = { event ->
        if (event is StorageEvent && event.key == versionKey) {
            updateNotificationsMutable.value += 1
        }
    }

    private val extensionListener: JsAny? =
        if (extensionStorageAvailable()) {
            addExtensionStorageListener(versionKey) { updateNotificationsMutable.value += 1 }
        } else {
            null
        }

    init {
        if (extensionListener == null) {
            window.addEventListener("storage", storageEventListener)
        }
    }

    override suspend fun <T> lock(block: suspend () -> T): T = block()

    override suspend fun <T> tryLock(block: suspend (Boolean) -> T): T = block(true)

    override suspend fun getVersion(): Int = readStoredString(versionKey)?.toIntOrNull() ?: 0

    override suspend fun incrementAndGetVersion(): Int {
        val newVersion = getVersion() + 1
        writeStoredString(versionKey, newVersion.toString())
        updateNotificationsMutable.value += 1
        return newVersion
    }

    fun removeStorageEventListener() {
        if (extensionListener != null) {
            removeExtensionStorageListener(extensionListener)
        } else {
            window.removeEventListener("storage", storageEventListener)
        }
    }
}

private suspend fun readStoredString(key: String): String? {
    if (!extensionStorageAvailable()) return localStorage.getItem(key)
    val result = CompletableDeferred<String?>()
    extensionStorageGet(key) { value, ok ->
        if (ok) result.complete(value) else result.completeExceptionally(IllegalStateException("Unable to read $key"))
    }
    val stored = result.await()
    val legacy = localStorage.getItem(key)
    if (stored == null && legacy != null) writeStoredString(key, legacy)
    if (legacy != null) localStorage.removeItem(key)
    return stored ?: legacy
}

private suspend fun writeStoredString(
    key: String,
    value: String,
) {
    if (!extensionStorageAvailable()) {
        localStorage.setItem(key, value)
        return
    }
    val result = CompletableDeferred<Boolean>()
    extensionStorageSet(key, value) { result.complete(it) }
    check(result.await()) { "Unable to save $key" }
}

private fun extensionStorageAvailable(): Boolean =
    js("(() => { try { return typeof browser !== 'undefined' && !!browser.storage && !!browser.storage.local; } catch (e) { return false; } })()")

private fun extensionStorageGet(
    key: String,
    done: (String?, Boolean) -> Unit,
): Unit =
    js(
        "(() => { try { browser.storage.local.get(key).then((r) => { const v = r ? r[key] : undefined; done(typeof v === 'string' ? v : null, true); }, () => done(null, false)); } catch (e) { done(null, false); } })()",
    )

private fun extensionStorageSet(
    key: String,
    value: String,
    done: (Boolean) -> Unit,
): Unit =
    js(
        "(() => { try { browser.storage.local.set({ [key]: value }).then(() => done(true), () => done(false)); } catch (e) { done(false); } })()",
    )

private fun addExtensionStorageListener(
    key: String,
    changed: () -> Unit,
): JsAny =
    js(
        "(() => { const listener = (changes, area) => { if (area === 'local' && changes[key]) changed(); }; browser.storage.onChanged.addListener(listener); return listener; })()",
    )

private fun removeExtensionStorageListener(listener: JsAny): Unit = js("browser.storage.onChanged.removeListener(listener)")
