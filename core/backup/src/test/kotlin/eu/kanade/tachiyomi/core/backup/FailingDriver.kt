package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import java.sql.SQLException

internal class FailingDriver(
    private val delegate: SqlDriver,
) : SqlDriver by delegate {
    var writes: Int = 0
        private set

    private var failOnWrite: Int = Int.MAX_VALUE

    private var failureFactory: () -> Throwable = { SQLException("Injected SQL failure") }

    fun failAt(
        writeNumber: Int,
        failure: () -> Throwable = { SQLException("Injected failure on write $writeNumber") },
    ) {
        writes = 0
        failOnWrite = writeNumber
        failureFactory = failure
    }

    fun disableFailure() {
        writes = 0
        failOnWrite = Int.MAX_VALUE
    }

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        writes += 1

        if (writes == failOnWrite) {
            throw failureFactory()
        }

        return delegate.execute(
            identifier = identifier,
            sql = sql,
            parameters = parameters,
            binders = binders,
        )
    }
}
