package dev.dimension.flare.data.database

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import org.w3c.dom.Worker
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

public actual fun createDatabaseDriver(): SQLiteDriver =
    SerialWebSQLiteDriver(
        delegate = WebWorkerSQLiteDriver(createSQLiteWorker()),
    )

@OptIn(ExperimentalWasmJsInterop::class)
private fun createSQLiteWorker(): Worker =
    js(
        "globalThis.location?.protocol === 'moz-extension:' ? (() => { " +
            "const worker = new SharedWorker(new URL('@androidx/sqlite-web-worker/shared-worker.js', import.meta.url), { type: 'module', name: 'kagari-sqlite' }); " +
            "const port = worker.port; " +
            "worker.onerror = (event) => port.onerror?.(event); " +
            "const lockName = 'kagari-sqlite-' + crypto.randomUUID(); " +
            "navigator.locks.request(lockName, () => { port.postMessage({ kagariClient: lockName }); return new Promise(() => {}); }); " +
            "const reloaded = 'kagari.sqlite.reloaded'; " +
            "const again = sessionStorage.getItem(reloaded) !== null; " +
            "const timer = setTimeout(() => { " +
            "if (sessionStorage.getItem(reloaded) === null) { " +
            "sessionStorage.setItem(reloaded, '1'); " +
            "try { " +
            "const key = 'kagari.sqlite.notStarted'; " +
            "const times = JSON.parse(localStorage.getItem(key) ?? '[]'); " +
            "localStorage.setItem(key, JSON.stringify([...times, new Date().toISOString()].slice(-50))); " +
            "} catch (error) { console.error(error); } " +
            "location.reload(); " +
            "} else if (again) { " +
            "port.onerror?.(new ErrorEvent('error', { message: 'The SQLite worker did not start.' })); " +
            "} " +
            "}, again ? 20000 : 5000); " +
            "port.addEventListener('message', (event) => { " +
            "if (!event.data?.kagariReady) return; " +
            "event.stopImmediatePropagation(); " +
            "clearTimeout(timer); " +
            "sessionStorage.removeItem(reloaded); " +
            "}); " +
            "return port; " +
            "})() : new Worker(new URL('@androidx/sqlite-web-worker/worker.js', import.meta.url), { type: 'module' })",
    )

internal actual fun RoomDatabase.refreshOnWritesFromOtherPages(fileName: String) {
    listenSQLiteWrites(fileName) { invalidationTracker.refreshAsync() }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun listenSQLiteWrites(
    fileName: String,
    onWrite: () -> Unit,
): Unit = js("void (new BroadcastChannel('kagari-sqlite-writes').onmessage = (event) => { if (event.data === fileName) onWrite(); })")
