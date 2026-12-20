/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package dev.dimension.flare.data.database

import androidx.sqlite.SQLITE_DATA_BLOB
import androidx.sqlite.SQLITE_DATA_FLOAT
import androidx.sqlite.SQLITE_DATA_INTEGER
import androidx.sqlite.SQLITE_DATA_NULL
import androidx.sqlite.SQLITE_DATA_TEXT
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteException
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.khronos.webgl.set
import org.w3c.dom.ErrorEvent
import org.w3c.dom.Worker
import kotlin.js.js

internal class WebWorkerSQLiteDriver(
    worker: Worker,
) : SQLiteDriver {
    private val databaseWorker = DatabaseWorker(worker)

    override val hasConnectionPool: Boolean
        get() = false

    override suspend fun open(fileName: String): SQLiteConnection = databaseWorker.open(fileName)
}

private class DatabaseWorker(
    private val worker: Worker,
) {
    private var nextMessageId = 0
    private val pendingMessages = mutableMapOf<Int, CompletableDeferred<WorkerMessage>>()
    private var broken: WebWorkerException? = null

    init {
        worker.onmessage = { event ->
            @Suppress("UNCHECKED_CAST_TO_EXTERNAL_INTERFACE")
            val message = event.data as WorkerMessage
            pendingMessages.remove(message.id)?.complete(message)
        }
        worker.onerror = { event ->
            val exception =
                WebWorkerException(
                    if (event is ErrorEvent) event.message else "An unknown error has occurred in the worker.",
                )
            broken = exception
            pendingMessages.values.toList().forEach { it.completeExceptionally(exception) }
            pendingMessages.clear()
        }
    }

    suspend fun open(fileName: String): WebWorkerSQLiteConnection {
        val result: OpenResult =
            request(
                newRequest<OpenRequest>("open").apply { this.fileName = fileName },
            )
        return WebWorkerSQLiteConnection(this, result.databaseId)
    }

    suspend fun prepare(
        databaseId: Int,
        sql: String,
        inTransactionSetter: (Boolean) -> Unit,
    ): WebWorkerSQLiteStatement {
        val result: PrepareResult =
            request(
                newRequest<PrepareRequest>("prepare").apply {
                    this.databaseId = databaseId
                    this.sql = sql
                },
            )
        return WebWorkerSQLiteStatement(
            databaseWorker = this,
            statementId = result.statementId,
            parameterCount = result.parameterCount,
            columnNames = Array(result.columnNames.length) { result.columnNames[it]!!.toString() },
            transactionOperation = WorkerTransaction.from(sql),
            inTransactionSetter = inTransactionSetter,
        )
    }

    suspend fun step(
        statementId: Int,
        bindings: JsArray<JsAny?>,
        inTransactionSetter: (Boolean) -> Unit,
    ): StatementResult {
        val result: StepResult =
            request(
                newRequest<StepRequest>("step").apply {
                    this.statementId = statementId
                    this.bindings = bindings
                },
            ) { message -> message.autocommit?.let { inTransactionSetter(!it.toBoolean()) } }
        return StatementResult(
            rows = result.rows,
            columnTypes = IntArray(result.columnTypes.length) { result.columnTypes[it]!!.toInt() },
        )
    }

    fun closeStatement(statementId: Int) {
        post(newRequest<CloseRequest>("close").apply { this.statementId = statementId })
    }

    fun closeDatabase(databaseId: Int) {
        post(newRequest<CloseRequest>("close").apply { this.databaseId = databaseId })
    }

    private fun post(data: JsAny): Int {
        val id = nextMessageId++
        if (broken != null) return id
        worker.postMessage(newMessage(id, data))
        return id
    }

    private suspend fun <T : JsAny> request(
        data: JsAny,
        onReply: (WorkerMessage) -> Unit = {},
    ): T {
        broken?.let { throw it }
        val id = nextMessageId++
        val completable = CompletableDeferred<WorkerMessage>()
        pendingMessages[id] = completable
        worker.postMessage(newMessage(id, data))
        val message =
            try {
                completable.await()
            } finally {
                pendingMessages.remove(id)
            }
        onReply(message)
        message.error?.let { throw resultError(it) }
        @Suppress("UNCHECKED_CAST")
        return message.data as T
    }

    private fun resultError(error: String): Throwable {
        val relevantPart = error.substringAfter("sqlite3 result code", missingDelimiterValue = "")
        if (relevantPart.isEmpty()) {
            return SQLiteException(error)
        }
        val indexOfColon = relevantPart.indexOf(":")
        val code = relevantPart.substring(0, indexOfColon).trim()
        val message = relevantPart.substring(indexOfColon + 1).trim()
        return SQLiteException(
            buildString {
                append("Error code: $code")
                if (message.isNotEmpty()) {
                    append(", message: $message")
                }
            },
        )
    }
}

private class WebWorkerSQLiteConnection(
    private val databaseWorker: DatabaseWorker,
    private val databaseId: Int,
) : SQLiteConnection {
    private var inTransaction = false
    private var isClosed = false

    override fun inTransaction(): Boolean {
        throwIfClosed()
        return inTransaction
    }

    override suspend fun prepare(sql: String): SQLiteStatement {
        throwIfClosed()
        return databaseWorker.prepare(databaseId, sql) { inTransaction = it }
    }

    override fun close() {
        if (!isClosed) {
            isClosed = true
            databaseWorker.closeDatabase(databaseId)
        }
    }

    private fun throwIfClosed() {
        if (isClosed) {
            throwSQLiteException(21, "connection is closed")
        }
    }
}

private class WebWorkerSQLiteStatement(
    private val databaseWorker: DatabaseWorker,
    private val statementId: Int,
    private val parameterCount: Int,
    private val columnNames: Array<String>,
    private val transactionOperation: WorkerTransaction?,
    private val inTransactionSetter: (Boolean) -> Unit,
) : SQLiteStatement {
    private var isClosed = false
    private var bindings: JsArray<JsAny?> = JsArray()
    private var rowIndex = -1
    private lateinit var result: StatementResult

    override fun bindBlob(
        index: Int,
        value: ByteArray,
    ) = bind(index, Uint8Array(value.size).apply { value.forEachIndexed { i, byte -> this[i] = byte } })

    override fun bindDouble(
        index: Int,
        value: Double,
    ) = bind(index, value.toJsNumber())

    override fun bindLong(
        index: Int,
        value: Long,
    ) = bind(index, value.toBigInt())

    override fun bindText(
        index: Int,
        value: String,
    ) = bind(index, value.toJsString())

    override fun bindNull(index: Int) = bind(index, null)

    override fun getBlob(index: Int): ByteArray = result.getByteArray(currentRow(index), index)

    override fun getDouble(index: Int): Double = result.getDouble(currentRow(index), index)

    override fun getLong(index: Int): Long = result.getLong(currentRow(index), index)

    override fun getText(index: Int): String = result.getString(currentRow(index), index)

    override fun isNull(index: Int): Boolean = getColumnType(index) == SQLITE_DATA_NULL

    override fun getColumnCount(): Int {
        throwIfClosed()
        return columnNames.size
    }

    override fun getColumnName(index: Int): String {
        throwIfClosed()
        throwIfInvalidColumn(index)
        return columnNames[index]
    }

    override fun getColumnType(index: Int): Int {
        val row = currentRow(index)
        val cachedType = result.columnTypes[index]
        val guessedType = result.getCellType(row, index)
        return when {
            guessedType == SQLITE_DATA_NULL -> SQLITE_DATA_NULL
            cachedType == SQLITE_DATA_NULL -> guessedType
            else -> cachedType
        }
    }

    override suspend fun step(): Boolean {
        throwIfClosed()
        if (rowIndex == -1) {
            if (transactionOperation != null) {
                withContext(NonCancellable) {
                    result = databaseWorker.step(statementId, bindings, inTransactionSetter)
                }
            } else {
                result = databaseWorker.step(statementId, bindings, inTransactionSetter)
            }
        }
        rowIndex++
        return rowIndex < result.size
    }

    override fun reset() {
        throwIfClosed()
        rowIndex = -1
    }

    override fun clearBindings() {
        throwIfClosed()
        bindings = JsArray()
    }

    override fun close() {
        if (!isClosed) {
            isClosed = true
            databaseWorker.closeStatement(statementId)
        }
    }

    private fun bind(
        index: Int,
        value: JsAny?,
    ) {
        throwIfClosed()
        if (index < 1 || index > parameterCount) {
            throwSQLiteException(25, "column index out of range")
        }
        bindings[index - 1] = value
    }

    private fun currentRow(index: Int): Int {
        throwIfClosed()
        if (rowIndex == -1) {
            throwSQLiteException(21, "no row")
        }
        throwIfInvalidColumn(index)
        return rowIndex
    }

    private fun throwIfInvalidColumn(index: Int) {
        if (index < 0 || index >= columnNames.size) {
            throwSQLiteException(25, "column index out of range")
        }
    }

    private fun throwIfClosed() {
        if (isClosed) {
            throwSQLiteException(21, "statement is closed")
        }
    }
}

private class StatementResult(
    private val rows: JsArray<JsArray<JsAny?>>,
    val columnTypes: IntArray,
) {
    val size: Int
        get() = rows.length

    private fun cell(
        rowIndex: Int,
        columnIndex: Int,
    ): JsAny = rows[rowIndex]!![columnIndex]!!

    fun getByteArray(
        rowIndex: Int,
        columnIndex: Int,
    ): ByteArray {
        val buffer = cell(rowIndex, columnIndex).unsafeCast<Uint8Array>()
        return ByteArray(buffer.length) { buffer[it] }
    }

    fun getDouble(
        rowIndex: Int,
        columnIndex: Int,
    ): Double = toNumber(cell(rowIndex, columnIndex))

    fun getLong(
        rowIndex: Int,
        columnIndex: Int,
    ): Long {
        val value = cell(rowIndex, columnIndex)
        return if (isBigInt(value)) bigIntToLong(value) else toNumber(value).toLong()
    }

    fun getString(
        rowIndex: Int,
        columnIndex: Int,
    ): String = cell(rowIndex, columnIndex).unsafeCast<JsString>().toString()

    fun getCellType(
        rowIndex: Int,
        columnIndex: Int,
    ): Int {
        val value = rows[rowIndex]!![columnIndex] ?: return SQLITE_DATA_NULL
        return when {
            value is JsString -> SQLITE_DATA_TEXT
            value is JsNumber -> SQLITE_DATA_FLOAT
            isBigInt(value) -> SQLITE_DATA_INTEGER
            value is Uint8Array -> SQLITE_DATA_BLOB
            else -> SQLITE_DATA_NULL
        }
    }
}

private enum class WorkerTransaction {
    Begin,
    End,
    ;

    companion object {
        fun from(sql: String): WorkerTransaction? {
            val normalized = sql.trim()
            return when {
                normalized.startsWith("BEGIN", ignoreCase = true) -> Begin
                normalized.startsWith("END", ignoreCase = true) ||
                    normalized.startsWith("COMMIT", ignoreCase = true) -> End
                normalized.startsWith("ROLLBACK", ignoreCase = true) &&
                    !normalized.contains(" TO ", ignoreCase = true) -> End
                else -> null
            }
        }
    }
}

private class WebWorkerException(
    message: String,
) : RuntimeException(message)

private fun throwSQLiteException(
    code: Int,
    message: String,
): Nothing = throw SQLiteException("Error code: $code, message: $message")

private external interface WorkerMessage : JsAny {
    var id: Int
    var data: JsAny?
    var error: String?
    var autocommit: JsBoolean?
}

private external interface Request : JsAny {
    var cmd: String
}

private external interface OpenRequest : Request {
    var fileName: String
}

private external interface OpenResult : JsAny {
    val databaseId: Int
}

private external interface PrepareRequest : Request {
    var databaseId: Int
    var sql: String
}

private external interface PrepareResult : JsAny {
    val statementId: Int
    val parameterCount: Int
    val columnNames: JsArray<JsString>
}

private external interface StepRequest : Request {
    var statementId: Int
    var bindings: JsArray<JsAny?>
}

private external interface StepResult : JsAny {
    val rows: JsArray<JsArray<JsAny?>>
    val columnTypes: JsArray<JsNumber>
}

private external interface CloseRequest : Request {
    var statementId: Int?
    var databaseId: Int?
}

private fun <T : Request> newRequest(cmd: String): T = newObject<T>().apply { this.cmd = cmd }

private fun newMessage(
    id: Int,
    data: JsAny,
): WorkerMessage =
    newObject<WorkerMessage>().apply {
        this.id = id
        this.data = data
        this.error = null
    }

private fun <T : JsAny> newObject(): T = js("({})")

private fun Long.toBigInt(): JsAny = longToBigInt(this)

private fun longToBigInt(value: Long): JsAny = js("value")

private fun bigIntToLong(value: JsAny): Long = js("BigInt.asIntN(64, value)")

private fun isBigInt(value: JsAny): Boolean = js("typeof value === 'bigint'")

private fun toNumber(value: JsAny): Double = js("Number(value)")
