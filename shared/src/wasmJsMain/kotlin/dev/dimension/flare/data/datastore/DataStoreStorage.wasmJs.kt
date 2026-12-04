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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import okio.Buffer
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import org.w3c.dom.StorageEvent
import org.w3c.dom.events.Event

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
        val stringData = localStorage.getItem(name)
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
        localStorage.setItem(name, stringData)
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

    init {
        window.addEventListener("storage", storageEventListener)
    }

    override suspend fun <T> lock(block: suspend () -> T): T = block()

    override suspend fun <T> tryLock(block: suspend (Boolean) -> T): T = block(true)

    override suspend fun getVersion(): Int = localStorage.getItem(versionKey)?.toIntOrNull() ?: 0

    override suspend fun incrementAndGetVersion(): Int {
        val newVersion = getVersion() + 1
        localStorage.setItem(versionKey, newVersion.toString())
        updateNotificationsMutable.value += 1
        return newVersion
    }

    fun removeStorageEventListener() {
        window.removeEventListener("storage", storageEventListener)
    }
}
