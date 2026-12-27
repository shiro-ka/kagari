package dev.dimension.flare.data.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class SerialWebSQLiteDriver(
    private val delegate: SQLiteDriver,
) : SQLiteDriver {
    private val openMutex = Mutex()
    private val connections = mutableMapOf<String, SerialWebSQLiteConnection>()

    override val hasConnectionPool: Boolean
        get() = false

    override suspend fun open(fileName: String): SQLiteConnection =
        openMutex.withLock {
            connections.getOrPut(fileName) {
                SerialWebSQLiteConnection(
                    delegate = delegate.open(fileName),
                    onClosed = {
                        connections.remove(fileName)
                    },
                )
            }
        }
}

private class SerialWebSQLiteConnection(
    private val delegate: SQLiteConnection,
    private val onClosed: () -> Unit,
) : SQLiteConnection {
    private val operationMutex = Mutex()
    private val savepoints = ArrayDeque<String>()
    private var isClosed = false
    private var transactionDepth = 0
    private var nextSavepointId = 0
    private var pendingInsert: InsertSql? = null
    private val pendingRows = mutableListOf<Array<Any?>>()
    private val idleStatements = LinkedHashMap<String, SQLiteStatement>()

    override fun inTransaction(): Boolean = transactionDepth > 0 || delegate.inTransaction()

    override suspend fun prepare(sql: String): SQLiteStatement {
        InsertSql.from(sql)?.let { return BatchedInsertStatement(it, this) }
        return operationMutex.withLock {
            if (tableChange.containsMatchIn(sql)) closeIdleStatements()
            SerialWebSQLiteStatement(
                sql = sql,
                delegate = idleStatements.remove(sql) ?: delegate.prepare(sql),
                connection = this,
                transactionOperation = TransactionOperation.from(sql),
            )
        }
    }

    fun release(
        sql: String,
        statement: SQLiteStatement,
        reusable: Boolean,
    ) {
        if (isClosed || !reusable || !reusableSql.containsMatchIn(sql)) {
            statement.close()
            return
        }
        statement.reset()
        statement.clearBindings()
        idleStatements.put(sql, statement)?.close()
        if (idleStatements.size > MAX_IDLE_STATEMENTS) {
            idleStatements.remove(idleStatements.keys.first())?.close()
        }
    }

    private fun closeIdleStatements() {
        idleStatements.values.forEach { it.close() }
        idleStatements.clear()
    }

    suspend fun insert(
        sql: InsertSql,
        row: Array<Any?>,
    ) {
        operationMutex.withLock {
            if (pendingInsert != sql || pendingRows.size >= sql.maxRows) flushInserts()
            pendingInsert = sql
            pendingRows += row
            if (!inTransaction()) flushInserts()
        }
    }

    private suspend fun flushInserts() {
        val insert = pendingInsert ?: return
        val rows = pendingRows.toList()
        discardInserts()
        val statement = delegate.prepare(insert.forRows(rows.size))
        try {
            var index = 1
            rows.forEach { row -> row.forEach { statement.bindValue(index++, it) } }
            statement.step()
        } finally {
            statement.close()
        }
    }

    private fun discardInserts() {
        pendingInsert = null
        pendingRows.clear()
    }

    override fun close() {
        if (isClosed) {
            return
        }
        isClosed = true
        closeIdleStatements()
        onClosed()
        delegate.close()
    }

    suspend fun step(
        statement: SQLiteStatement,
        operation: TransactionOperation,
    ): Boolean =
        operationMutex.withLock {
            when (operation) {
                TransactionOperation.Begin -> beginTransaction(statement)
                TransactionOperation.Commit -> commitTransaction(statement)
                TransactionOperation.Rollback -> rollbackTransaction(statement)
                TransactionOperation.None -> {
                    flushInserts()
                    statement.step()
                }
            }
        }

    private suspend fun beginTransaction(statement: SQLiteStatement): Boolean {
        flushInserts()
        if (transactionDepth > 0) {
            val savepoint = nextSavepoint()
            executeDirect("SAVEPOINT $savepoint")
            savepoints.addLast(savepoint)
            transactionDepth += 1
            return false
        }
        val result = statement.step()
        transactionDepth = 1
        return result
    }

    private suspend fun commitTransaction(statement: SQLiteStatement): Boolean {
        try {
            flushInserts()
        } catch (e: Throwable) {
            withContext(NonCancellable) { abandonTransaction() }
            throw e
        }
        if (transactionDepth > 1) {
            val savepoint = savepoints.removeLast()
            executeDirect("RELEASE SAVEPOINT $savepoint")
            transactionDepth -= 1
            return false
        }
        val result = statement.step()
        transactionDepth = 0
        savepoints.clear()
        return result
    }

    private suspend fun abandonTransaction() {
        if (transactionDepth > 1) {
            val savepoint = savepoints.removeLast()
            executeDirect("ROLLBACK TO SAVEPOINT $savepoint")
            executeDirect("RELEASE SAVEPOINT $savepoint")
            transactionDepth -= 1
            return
        }
        try {
            executeDirect("ROLLBACK TRANSACTION")
        } finally {
            transactionDepth = 0
            savepoints.clear()
        }
    }

    private suspend fun rollbackTransaction(statement: SQLiteStatement): Boolean {
        discardInserts()
        if (transactionDepth > 1) {
            val savepoint = savepoints.removeLast()
            executeDirect("ROLLBACK TO SAVEPOINT $savepoint")
            executeDirect("RELEASE SAVEPOINT $savepoint")
            transactionDepth -= 1
            return false
        }
        try {
            return statement.step()
        } finally {
            transactionDepth = 0
            savepoints.clear()
        }
    }

    private suspend fun executeDirect(sql: String) {
        val statement = delegate.prepare(sql)
        try {
            statement.step()
        } finally {
            statement.close()
        }
    }

    private fun nextSavepoint(): String = "room_nested_${nextSavepointId++}"

    private companion object {
        const val MAX_IDLE_STATEMENTS = 100
        val tableChange = Regex("^\\s*(CREATE|DROP|ALTER)\\s+(VIRTUAL\\s+)?TABLE", RegexOption.IGNORE_CASE)
        val reusableSql =
            Regex(
                "^\\s*(SELECT|UPDATE|DELETE|INSERT|BEGIN|END|COMMIT|ROLLBACK|SAVEPOINT|RELEASE)\\b",
                RegexOption.IGNORE_CASE,
            )
    }
}

private class SerialWebSQLiteStatement(
    private val sql: String,
    private val delegate: SQLiteStatement,
    private val connection: SerialWebSQLiteConnection,
    private val transactionOperation: TransactionOperation,
) : SQLiteStatement {
    private var isClosed = false
    private var running = false

    override fun bindBlob(
        index: Int,
        value: ByteArray,
    ) = delegate.bindBlob(index, value)

    override fun bindDouble(
        index: Int,
        value: Double,
    ) = delegate.bindDouble(index, value)

    override fun bindFloat(
        index: Int,
        value: Float,
    ) = delegate.bindFloat(index, value)

    override fun bindLong(
        index: Int,
        value: Long,
    ) = delegate.bindLong(index, value)

    override fun bindInt(
        index: Int,
        value: Int,
    ) = delegate.bindInt(index, value)

    override fun bindBoolean(
        index: Int,
        value: Boolean,
    ) = delegate.bindBoolean(index, value)

    override fun bindText(
        index: Int,
        value: String,
    ) = delegate.bindText(index, value)

    override fun bindNull(index: Int) = delegate.bindNull(index)

    override fun getBlob(index: Int): ByteArray = delegate.getBlob(index)

    override fun getDouble(index: Int): Double = delegate.getDouble(index)

    override fun getFloat(index: Int): Float = delegate.getFloat(index)

    override fun getLong(index: Int): Long = delegate.getLong(index)

    override fun getInt(index: Int): Int = delegate.getInt(index)

    override fun getBoolean(index: Int): Boolean = delegate.getBoolean(index)

    override fun getText(index: Int): String = delegate.getText(index)

    override fun isNull(index: Int): Boolean = delegate.isNull(index)

    override fun getColumnCount(): Int = delegate.getColumnCount()

    override fun getColumnName(index: Int): String = delegate.getColumnName(index)

    override fun getColumnNames(): List<String> = delegate.getColumnNames()

    override fun getColumnType(index: Int): Int = delegate.getColumnType(index)

    override suspend fun step(): Boolean {
        running = true
        return connection.step(delegate, transactionOperation).also { running = false }
    }

    override fun reset() = delegate.reset()

    override fun clearBindings() = delegate.clearBindings()

    override fun close() {
        if (isClosed) return
        isClosed = true
        connection.release(sql, delegate, reusable = !running)
    }
}

private class BatchedInsertStatement(
    private val sql: InsertSql,
    private val connection: SerialWebSQLiteConnection,
) : SQLiteStatement {
    private val row = arrayOfNulls<Any?>(sql.parameterCount)

    private fun bind(
        index: Int,
        value: Any?,
    ) {
        row[index - 1] = value
    }

    override fun bindBlob(
        index: Int,
        value: ByteArray,
    ) = bind(index, value)

    override fun bindDouble(
        index: Int,
        value: Double,
    ) = bind(index, value)

    override fun bindLong(
        index: Int,
        value: Long,
    ) = bind(index, value)

    override fun bindText(
        index: Int,
        value: String,
    ) = bind(index, value)

    override fun bindNull(index: Int) = bind(index, null)

    override fun getBlob(index: Int): ByteArray = noRow()

    override fun getDouble(index: Int): Double = noRow()

    override fun getLong(index: Int): Long = noRow()

    override fun getText(index: Int): String = noRow()

    override fun isNull(index: Int): Boolean = noRow()

    override fun getColumnCount(): Int = 0

    override fun getColumnName(index: Int): String = noRow()

    override fun getColumnType(index: Int): Int = noRow()

    override suspend fun step(): Boolean {
        connection.insert(sql, row.copyOf())
        return false
    }

    override fun reset() = Unit

    override fun clearBindings() = row.fill(null)

    override fun close() = Unit

    private fun noRow(): Nothing = error("INSERT has no rows")
}

private fun SQLiteStatement.bindValue(
    index: Int,
    value: Any?,
) {
    when (value) {
        null -> bindNull(index)
        is ByteArray -> bindBlob(index, value)
        is Double -> bindDouble(index, value)
        is Long -> bindLong(index, value)
        is String -> bindText(index, value)
        else -> error("Unsupported value")
    }
}

private data class InsertSql(
    private val head: String,
    private val values: String,
) {
    val parameterCount = values.count { it == '?' }
    val maxRows = minOf(MAX_ROWS, MAX_PARAMETERS / parameterCount)

    fun forRows(count: Int): String = head + List(count) { values }.joinToString(",")

    companion object {
        private const val MAX_ROWS = 100
        private const val MAX_PARAMETERS = 30_000
        private val pattern = Regex("""^(INSERT OR \w+ INTO `\w+` \([^)]*\) VALUES )(\((?:\?|nullif\(\?, 0\))(?:,(?:\?|nullif\(\?, 0\)))*\))$""")

        fun from(sql: String): InsertSql? =
            pattern.matchEntire(sql)?.let { InsertSql(it.groupValues[1], it.groupValues[2]) }
    }
}

private enum class TransactionOperation {
    Begin,
    Commit,
    Rollback,
    None,
    ;

    companion object {
        fun from(sql: String): TransactionOperation {
            val normalized = sql.trimStart().uppercase()
            return when {
                normalized.startsWith("BEGIN") -> Begin
                normalized.startsWith("COMMIT") || normalized.startsWith("END") -> Commit
                normalized.startsWith("ROLLBACK") && !normalized.startsWith("ROLLBACK TO") -> Rollback
                else -> None
            }
        }
    }
}
